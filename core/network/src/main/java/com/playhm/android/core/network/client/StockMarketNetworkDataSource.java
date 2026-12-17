package com.playhm.android.core.network.client;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.error.WanErrorKind;
import com.playhm.android.core.model.*;
import com.playhm.android.core.network.di.PlainExternalOkHttp;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CancellationException;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.inject.Inject;
import javax.inject.Singleton;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

@Singleton
public final class StockMarketNetworkDataSource {
    public static final String SOURCE_TENCENT = "腾讯行情";
    public static final String SOURCE_EAST_MONEY = "东方财富";
    public static final List<String> CORE_A_SHARE_INDICES = List.of("sh000001", "sz399001", "sz399006");

    private static final String TENCENT_SMARTBOX_BASE_URL = "https://smartbox.gtimg.cn";
    private static final String TENCENT_QUOTE_BASE_URL = "https://qt.gtimg.cn";
    private static final String TENCENT_IFZQ_BASE_URL = "https://web.ifzq.gtimg.cn";
    private static final String TENCENT_PROXY_IFZQ_BASE_URL = "https://proxy.finance.qq.com/ifzqgtimg";
    private static final String EAST_MONEY_SEARCH_BASE_URL = "https://searchapi.eastmoney.com";
    private static final String EAST_MONEY_PUSH_BASE_URL = "https://push2.eastmoney.com";
    private static final String EAST_MONEY_HIS_BASE_URL = "https://push2his.eastmoney.com";

    private static final String EAST_MONEY_SUGGEST_TOKEN = "D43BF722C8E33BDC906FB84D85E326E8";
    private static final String EAST_MONEY_UT_TOKEN = "f057cbcbce2a86e2866ab8877db1d059";
    private static final String EAST_MONEY_KLINE_UT_TOKEN = "fa5fd1943c7b386f172d6893dbfba10b";
    private static final int MAX_SEARCH_RESULTS = 25;
    private static final String DESKTOP_UA =
        "Mozilla/5.0 (Linux; Android 15; PlayHM) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36";

    private static final Set<String> SUPPORTED_MARKETS = Set.of("sh", "sz", "bj");
    private static final Charset GB18030_CHARSET = resolveGb18030();
    private static final ZoneId CN_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter QUOTE_TIME_FMT = DateTimeFormatter.ofPattern("MM-dd HH:mm:ss");
    private static final Pattern UNICODE_ESCAPE_REGEX = Pattern.compile("\\\\u([0-9a-fA-F]{4})");
    private static final Pattern WHITESPACE_REGEX = Pattern.compile("\\s+");

    private final OkHttpClient httpClient;
    private final String tencentSmartboxBaseUrl;
    private final String tencentQuoteBaseUrl;
    private final List<String> tencentIfzqBaseUrls;
    private final String eastMoneySearchBaseUrl;
    private final String eastMoneyPushBaseUrl;
    private final String eastMoneyHisBaseUrl;

    @Inject
    public StockMarketNetworkDataSource(@PlainExternalOkHttp @NonNull OkHttpClient plainHttpClient) {
        this(
            plainHttpClient.newBuilder()
                .followRedirects(true)
                .followSslRedirects(true)
                .connectTimeout(10_000L, TimeUnit.MILLISECONDS)
                .readTimeout(12_000L, TimeUnit.MILLISECONDS)
                .build(),
            TENCENT_SMARTBOX_BASE_URL,
            TENCENT_QUOTE_BASE_URL,
            List.of(TENCENT_IFZQ_BASE_URL, TENCENT_PROXY_IFZQ_BASE_URL),
            EAST_MONEY_SEARCH_BASE_URL,
            EAST_MONEY_PUSH_BASE_URL,
            EAST_MONEY_HIS_BASE_URL
        );
    }

    @VisibleForTesting
    public StockMarketNetworkDataSource(
        @NonNull OkHttpClient httpClient,
        @NonNull String tencentSmartboxBaseUrl,
        @NonNull String tencentQuoteBaseUrl,
        @NonNull List<String> tencentIfzqBaseUrls,
        @NonNull String eastMoneySearchBaseUrl,
        @NonNull String eastMoneyPushBaseUrl,
        @NonNull String eastMoneyHisBaseUrl
    ) {
        this.httpClient = httpClient;
        this.tencentSmartboxBaseUrl = tencentSmartboxBaseUrl;
        this.tencentQuoteBaseUrl = tencentQuoteBaseUrl;
        this.tencentIfzqBaseUrls = tencentIfzqBaseUrls;
        this.eastMoneySearchBaseUrl = eastMoneySearchBaseUrl;
        this.eastMoneyPushBaseUrl = eastMoneyPushBaseUrl;
        this.eastMoneyHisBaseUrl = eastMoneyHisBaseUrl;
    }

    @NonNull
    public List<StockSearchCandidate> searchStocks(@NonNull String keyword) throws WanError {
        String cleanQuery = keyword.trim();
        if (cleanQuery.isEmpty()) return Collections.emptyList();

        LinkedHashMap<String, StockSearchCandidate> candidates = new LinkedHashMap<>();
        Throwable primaryErr = null;
        try {
            for (StockSearchCandidate item : searchViaTencentSmartbox(cleanQuery)) {
                candidates.putIfAbsent(item.symbol, item);
            }
        } catch (CancellationException ce) {
            throw ce;
        } catch (Throwable t) {
            primaryErr = t;
        }

        if (candidates.isEmpty()) {
            try {
                for (StockSearchCandidate item : searchViaEastMoney(cleanQuery)) {
                    candidates.putIfAbsent(item.symbol, item);
                }
            } catch (CancellationException ce) {
                throw ce;
            } catch (Throwable fallbackErr) {
                if (primaryErr != null && inferDirectCodeCandidate(cleanQuery) == null) {
                    throw WanError.fromThrowable(fallbackErr);
                }
            }
        }

        StockSearchCandidate direct = inferDirectCodeCandidate(cleanQuery);
        if (direct != null) candidates.putIfAbsent(direct.symbol, direct);

        List<StockSearchCandidate> rawList = new ArrayList<>();
        for (StockSearchCandidate c : candidates.values()) {
            rawList.add(c);
            if (rawList.size() >= MAX_SEARCH_RESULTS) break;
        }
        if (rawList.isEmpty()) return Collections.emptyList();

        Map<String, StockQuoteDetail> quotesBySymbol = new HashMap<>();
        try {
            List<String> syms = new ArrayList<>(rawList.size());
            for (StockSearchCandidate c : rawList) syms.add(c.symbol);
            for (StockQuoteDetail q : fetchBatchQuotes(syms)) quotesBySymbol.put(q.symbol, q);
        } catch (Exception ignored) { }

        List<StockSearchCandidate> out = new ArrayList<>();
        for (StockSearchCandidate c : rawList) {
            StockQuoteDetail live = quotesBySymbol.get(c.symbol);
            if (live != null) {
                String name = live.name.isBlank() ? c.name : live.name;
                out.add(new StockSearchCandidate(c.symbol, c.code, name, c.pinyin, live.board,
                    live.price, live.change, live.changePercent));
            } else if (!c.name.isBlank()) {
                out.add(c);
            }
        }
        return out;
    }

    @NonNull
    public List<StockQuoteDetail> fetchBatchQuotes(@NonNull List<String> symbols) throws WanError {
        LinkedHashSet<String> normSet = new LinkedHashSet<>();
        for (String s : symbols) {
            String n = normalizeSymbol(s);
            if (n != null) normSet.add(n);
        }
        if (normSet.isEmpty()) return Collections.emptyList();
        List<String> normalized = new ArrayList<>(normSet);

        Throwable lastErr = null;
        try {
            List<StockQuoteDetail> primary = fetchQuotesViaTencent(normalized);
            if (!primary.isEmpty()) return primary;
        } catch (CancellationException ce) {
            throw ce;
        } catch (Throwable t) {
            lastErr = t;
        }

        List<StockQuoteDetail> fallback = new ArrayList<>();
        int limit = Math.min(30, normalized.size());
        for (int i = 0; i < limit; i++) {
            try {
                fallback.add(fetchSingleQuoteViaEastMoney(normalized.get(i)));
            } catch (CancellationException ce) {
                throw ce;
            } catch (Throwable t) {
                lastErr = t;
            }
        }
        if (!fallback.isEmpty()) return fallback;
        throw lastErr != null ? WanError.fromThrowable(lastErr) : WanError.network("实时行情获取失败");
    }

    @NonNull
    public StockQuoteDetail fetchStockQuote(@NonNull String symbol) throws WanError {
        String norm = normalizeSymbol(symbol);
        if (norm == null) throw new WanError(WanErrorKind.CLIENT, "无效的股票代码: " + symbol);
        Throwable primaryErr;
        try {
            List<StockQuoteDetail> list = fetchQuotesViaTencent(List.of(norm));
            if (!list.isEmpty()) return list.get(0);
            primaryErr = new WanError(WanErrorKind.CLIENT, "腾讯未返回该标的行情: " + norm);
        } catch (CancellationException ce) {
            throw ce;
        } catch (Throwable t) {
            primaryErr = t;
        }
        try {
            return fetchSingleQuoteViaEastMoney(norm);
        } catch (CancellationException ce) {
            throw ce;
        } catch (Throwable fbErr) {
            if (fbErr instanceof WanError we) throw we;
            String msg = fbErr.getMessage() != null ? fbErr.getMessage()
                : (primaryErr.getMessage() != null ? primaryErr.getMessage() : "个股盘口获取失败");
            throw WanError.network(msg, fbErr);
        }
    }

    @NonNull
    public StockIntradaySeries fetchIntradaySeries(@NonNull String symbol, int days) throws WanError {
        String norm = normalizeSymbol(symbol);
        if (norm == null) throw new WanError(WanErrorKind.CLIENT, "无效的股票代码: " + symbol);
        int targetDays = days >= 5 ? 5 : 1;
        Throwable lastErr = null;
        for (String baseUrl : tencentIfzqBaseUrls) {
            try {
                return fetchIntradayViaTencentDayQuery(baseUrl, norm, targetDays);
            } catch (CancellationException ce) {
                throw ce;
            } catch (Throwable t) {
                lastErr = t;
            }
        }
        try {
            return fetchIntradayViaEastMoney(norm, targetDays);
        } catch (CancellationException ce) {
            throw ce;
        } catch (Throwable fbErr) {
            if (fbErr instanceof WanError we) throw we;
            String msg = fbErr.getMessage() != null ? fbErr.getMessage()
                : (lastErr != null && lastErr.getMessage() != null ? lastErr.getMessage() : "分时走势获取失败");
            throw WanError.network(msg, fbErr);
        }
    }

    @NonNull
    public StockKlineSeries fetchKlineSeries(@NonNull String symbol, @NonNull StockChartPeriod period, int count) throws WanError {
        String norm = normalizeSymbol(symbol);
        if (norm == null) throw new WanError(WanErrorKind.CLIENT, "无效的股票代码: " + symbol);
        int safeCount = Math.max(30, Math.min(320, count));
        String tencentPeriod = period == StockChartPeriod.KLINE_WEEK ? "week"
            : (period == StockChartPeriod.KLINE_MONTH ? "month" : "day");
        Throwable lastErr = null;
        for (String baseUrl : tencentIfzqBaseUrls) {
            try {
                return fetchKlineViaTencent(baseUrl, norm, period, tencentPeriod, safeCount);
            } catch (CancellationException ce) {
                throw ce;
            } catch (Throwable t) {
                lastErr = t;
            }
        }
        try {
            return fetchKlineViaEastMoney(norm, period, safeCount);
        } catch (CancellationException ce) {
            throw ce;
        } catch (Throwable fbErr) {
            if (fbErr instanceof WanError we) throw we;
            String msg = fbErr.getMessage() != null ? fbErr.getMessage()
                : (lastErr != null && lastErr.getMessage() != null ? lastErr.getMessage() : "K线行情获取失败");
            throw WanError.network(msg, fbErr);
        }
    }

    private List<StockSearchCandidate> searchViaTencentSmartbox(String keyword) throws WanError {
        HttpUrl url = HttpUrl.get(tencentSmartboxBaseUrl + "/s3/").newBuilder()
            .addQueryParameter("v", "2").addQueryParameter("t", "all")
            .addQueryParameter("c", "1").addQueryParameter("q", keyword).build();
        String rawText = executeSmartText(new Request.Builder().url(url).get()
            .header("User-Agent", DESKTOP_UA).header("Referer", "https://gu.qq.com/").build());
        String inner = extractQuotedPayload(rawText, "v_hint");
        if (inner == null) inner = rawText.trim();
        String unescaped = decodeUnicodeEscapes(inner);
        if (unescaped.isBlank() || unescaped.equals("N")) return Collections.emptyList();
        List<StockSearchCandidate> results = new ArrayList<>();
        for (String record : unescaped.split("\\^")) {
            String[] parts = record.split("~", -1);
            if (parts.length < 4) continue;
            String market = parts[0].trim().toLowerCase(Locale.ROOT);
            String code = parts[1].trim();
            String name = parts[2].trim();
            String pinyin = parts[3].trim().toUpperCase(Locale.ROOT);
            String secType = parts.length > 4 ? parts[4].trim().toUpperCase(Locale.ROOT) : "";
            if (!SUPPORTED_MARKETS.contains(market) || code.length() != 6 || !isAllDigits(code)) continue;
            if (!isSupportedTencentSecType(secType)) continue;
            results.add(new StockSearchCandidate(market + code, code, name, pinyin,
                classifyBoard(market, code, secType), null, null, null));
        }
        return results;
    }

    private List<StockSearchCandidate> searchViaEastMoney(String keyword) throws WanError {
        HttpUrl url = HttpUrl.get(eastMoneySearchBaseUrl + "/api/suggest/get").newBuilder()
            .addQueryParameter("input", keyword).addQueryParameter("type", "14")
            .addQueryParameter("token", EAST_MONEY_SUGGEST_TOKEN).addQueryParameter("count", "20").build();
        JsonObject root = parseJsonObj(executeSmartText(new Request.Builder().url(url).get()
            .header("User-Agent", DESKTOP_UA).header("Referer", "https://quote.eastmoney.com/").build()));
        if (root == null) return Collections.emptyList();
        JsonObject table = getObj(root, "QuotationCodeTable");
        JsonArray arr = table != null ? getArr(table, "Data") : null;
        if (arr == null) return Collections.emptyList();
        List<StockSearchCandidate> results = new ArrayList<>();
        for (JsonElement elem : arr) {
            if (!elem.isJsonObject()) continue;
            JsonObject o = elem.getAsJsonObject();
            String code = trimOrEmpty(str(o, "Code"));
            String name = trimOrEmpty(str(o, "Name"));
            String pinyin = trimOrEmpty(str(o, "PinYin")).toUpperCase(Locale.ROOT);
            String secTypeName = trimOrEmpty(str(o, "SecurityTypeName"));
            String mktNum = trimOrEmpty(str(o, "MktNum"));
            String quoteId = trimOrEmpty(str(o, "QuoteID"));
            if (code.length() != 6 || !isAllDigits(code) || name.isBlank()) continue;
            String market = resolveEastMoneyMarketPrefix(code, secTypeName, mktNum, quoteId);
            if (market == null) continue;
            results.add(new StockSearchCandidate(market + code, code, name, pinyin,
                classifyBoardFromEastMoney(market, code, secTypeName), null, null, null));
        }
        return results;
    }

    private List<StockQuoteDetail> fetchQuotesViaTencent(List<String> symbols) throws WanError {
        String base = tencentQuoteBaseUrl.endsWith("/")
            ? tencentQuoteBaseUrl.substring(0, tencentQuoteBaseUrl.length() - 1) : tencentQuoteBaseUrl;
        HttpUrl url = HttpUrl.get(base + "/q=" + String.join(",", symbols));
        String rawText = executeSmartText(new Request.Builder().url(url).get()
            .header("User-Agent", DESKTOP_UA).header("Referer", "https://gu.qq.com/").build());
        List<StockQuoteDetail> quotes = new ArrayList<>();
        for (String line : rawText.split("[;\\n]")) {
            String trimmed = line.trim();
            if (!trimmed.startsWith("v_") || trimmed.startsWith("v_pv_none_match")) continue;
            int eq = trimmed.indexOf('=');
            if (eq <= 2) continue;
            String rawSym = trimmed.substring(2, eq).trim().toLowerCase(Locale.ROOT);
            String payload = trimmed.substring(eq + 1).trim();
            if (payload.startsWith("\"") && payload.endsWith("\"") && payload.length() >= 2) {
                payload = payload.substring(1, payload.length() - 1);
            }
            StockQuoteDetail detail = parseTencentQuoteFields(rawSym, Arrays.asList(payload.split("~", -1)));
            if (detail != null) quotes.add(detail);
        }
        return quotes;
    }

    @VisibleForTesting
    @Nullable
    public StockQuoteDetail parseTencentQuoteFields(@NonNull String symbol, @NonNull List<String> f) {
        if (f.size() < 35) return null;
        String name = trimOrEmpty(at(f, 1));
        String code = trimOrEmpty(at(f, 2));
        if (code.isBlank() && symbol.length() > 2) code = symbol.substring(2);
        Double priceObj = doubleAt(f, 3);
        if (priceObj == null) return null;
        double price = priceObj;
        if (name.isBlank() && price <= 0.0) return null;

        double prevClose = doubleAt(f, 4) != null ? doubleAt(f, 4) : price;
        double open = doubleAt(f, 5) != null ? doubleAt(f, 5) : prevClose;
        long volumeHands = longAt(f, 6) != null ? longAt(f, 6) : 0L;
        long outerHands = longAt(f, 7) != null ? longAt(f, 7) : 0L;
        long innerHands = longAt(f, 8) != null ? longAt(f, 8) : 0L;

        double change = doubleAt(f, 31) != null ? doubleAt(f, 31) : (prevClose > 0 ? price - prevClose : 0.0);
        double changePct = doubleAt(f, 32) != null ? doubleAt(f, 32)
            : (prevClose > 0 ? ((price - prevClose) / prevClose) * 100.0 : 0.0);
        Double highRaw = doubleAt(f, 33);
        Double lowRaw = doubleAt(f, 34);
        double high = (highRaw != null && highRaw > 0) ? highRaw : Math.max(price, open);
        double low = (lowRaw != null && lowRaw > 0) ? lowRaw : Math.min(price, open);

        double amountWan = doubleAt(f, 37) != null ? doubleAt(f, 37) : 0.0;
        double amountYuan = amountWan * 10_000.0;
        if (amountYuan <= 0.0) {
            String slot35 = at(f, 35);
            if (slot35 != null) {
                String[] sp = slot35.split("/");
                if (sp.length > 2) {
                    Double parsed = parseDouble(sp[2]);
                    if (parsed != null) amountYuan = parsed;
                }
            }
        }

        boolean isIndex = isIndexSymbol(symbol, code);
        String prefix = symbol.length() >= 2 ? symbol.substring(0, 2) : "";
        StockMarketBoard board = classifyBoard(prefix, code, isIndex ? "ZS" : "");
        List<StockBookLevel> bids = new ArrayList<>();
        List<StockBookLevel> asks = new ArrayList<>();
        if (!isIndex && f.size() >= 29) {
            for (int lvl = 1; lvl <= 5; lvl++) {
                double bp = doubleAt(f, 9 + (lvl - 1) * 2) != null ? doubleAt(f, 9 + (lvl - 1) * 2) : 0.0;
                long bv = longAt(f, 10 + (lvl - 1) * 2) != null ? longAt(f, 10 + (lvl - 1) * 2) : 0L;
                if (bp > 0.0 || bv > 0L) bids.add(new StockBookLevel(lvl, bp, bv));
                double ap = doubleAt(f, 19 + (lvl - 1) * 2) != null ? doubleAt(f, 19 + (lvl - 1) * 2) : 0.0;
                long av = longAt(f, 20 + (lvl - 1) * 2) != null ? longAt(f, 20 + (lvl - 1) * 2) : 0L;
                if (ap > 0.0 || av > 0L) asks.add(new StockBookLevel(lvl, ap, av));
            }
        }
        Double limitUp = isIndex ? null : positiveOrNull(doubleAt(f, 47));
        Double limitDown = isIndex ? null : positiveOrNull(doubleAt(f, 48));
        return new StockQuoteDetail(
            symbol, code, name, board, price, prevClose, open, high, low, change, changePct,
            volumeHands, amountYuan, doubleAt(f, 38), doubleAt(f, 43), doubleAt(f, 49),
            doubleAt(f, 39), isIndex ? null : doubleAt(f, 46),
            isIndex ? null : doubleAt(f, 45), isIndex ? null : doubleAt(f, 44),
            limitUp, limitDown, outerHands, innerHands, bids, asks,
            formatTencentQuoteTimestamp(trimOrEmpty(at(f, 30))), SOURCE_TENCENT, isIndex
        );
    }

    private StockQuoteDetail fetchSingleQuoteViaEastMoney(String symbol) throws WanError {
        HttpUrl url = HttpUrl.get(eastMoneyPushBaseUrl + "/api/qt/stock/get").newBuilder()
            .addQueryParameter("secid", toEastMoneySecId(symbol))
            .addQueryParameter("fltt", "2").addQueryParameter("invt", "2")
            .addQueryParameter("ut", EAST_MONEY_UT_TOKEN)
            .addQueryParameter("fields",
                "f43,f44,f45,f46,f47,f48,f49,f50,f51,f52,f57,f58,f60,f86,"
                    + "f116,f117,f161,f162,f167,f168,f169,f170,f171,"
                    + "f19,f20,f17,f18,f15,f16,f13,f14,f11,f12,"
                    + "f39,f40,f37,f38,f35,f36,f33,f34,f31,f32")
            .build();
        JsonObject root = parseJsonObj(executeSmartText(new Request.Builder().url(url).get()
            .header("User-Agent", DESKTOP_UA).header("Referer", "https://quote.eastmoney.com/").build()));
        if (root == null) throw new WanError(WanErrorKind.PARSE, "东方财富盘口 JSON 格式错误");
        JsonObject data = getObj(root, "data");
        if (data == null) throw new WanError(WanErrorKind.SERVER, "东方财富盘口数据为空");

        String code = trimOrEmpty(str(data, "f57"));
        if (code.isBlank() && symbol.length() > 2) code = symbol.substring(2);
        String name = trimOrEmpty(str(data, "f58"));
        double prevClose = num(data, "f60") != null ? num(data, "f60") : 0.0;
        double price = num(data, "f43") != null ? num(data, "f43") : prevClose;
        double open = num(data, "f46") != null ? num(data, "f46") : prevClose;
        double high = num(data, "f44") != null ? num(data, "f44") : Math.max(price, open);
        double low = num(data, "f45") != null ? num(data, "f45") : Math.min(price, open);
        boolean isIndex = isIndexSymbol(symbol, code);
        String prefix = symbol.length() >= 2 ? symbol.substring(0, 2) : "";
        StockMarketBoard board = classifyBoard(prefix, code, isIndex ? "ZS" : "");

        String[][] bidKeys = { {"f19","f20"},{"f17","f18"},{"f15","f16"},{"f13","f14"},{"f11","f12"} };
        String[][] askKeys = { {"f39","f40"},{"f37","f38"},{"f35","f36"},{"f33","f34"},{"f31","f32"} };
        List<StockBookLevel> bids = new ArrayList<>();
        List<StockBookLevel> asks = new ArrayList<>();
        if (!isIndex) {
            for (int i = 0; i < 5; i++) {
                double bp = num(data, bidKeys[i][0]) != null ? num(data, bidKeys[i][0]) : 0.0;
                long bv = numLong(data, bidKeys[i][1]);
                if (bp > 0.0 || bv > 0L) bids.add(new StockBookLevel(i + 1, bp, bv));
                double ap = num(data, askKeys[i][0]) != null ? num(data, askKeys[i][0]) : 0.0;
                long av = numLong(data, askKeys[i][1]);
                if (ap > 0.0 || av > 0L) asks.add(new StockBookLevel(i + 1, ap, av));
            }
        }
        long epochSec = numLong(data, "f86");
        String formattedTime = epochSec > 0L ? Instant.ofEpochSecond(epochSec).atZone(CN_ZONE).format(QUOTE_TIME_FMT) : "";
        double change = num(data, "f169") != null ? num(data, "f169") : (price - prevClose);
        double changePct = num(data, "f170") != null ? num(data, "f170")
            : (prevClose > 0 ? ((price - prevClose) / prevClose) * 100.0 : 0.0);
        Double mcap = num(data, "f116");
        Double fcap = num(data, "f117");
        return new StockQuoteDetail(
            symbol, code, name, board, price, prevClose, open, high, low, change, changePct,
            numLong(data, "f47"), num(data, "f48") != null ? num(data, "f48") : 0.0,
            num(data, "f168"), num(data, "f171"), num(data, "f50"), num(data, "f162"),
            isIndex ? null : num(data, "f167"),
            (isIndex || mcap == null) ? null : mcap / 100_000_000.0,
            (isIndex || fcap == null) ? null : fcap / 100_000_000.0,
            isIndex ? null : positiveOrNull(num(data, "f51")),
            isIndex ? null : positiveOrNull(num(data, "f52")),
            numLong(data, "f49"), numLong(data, "f161"),
            bids, asks, formattedTime, SOURCE_EAST_MONEY, isIndex
        );
    }

    private StockIntradaySeries fetchIntradayViaTencentDayQuery(String baseUrl, String symbol, int days) throws WanError {
        HttpUrl url = HttpUrl.get(baseUrl + "/appstock/app/day/query").newBuilder()
            .addQueryParameter("code", symbol).build();
        JsonObject root = parseJsonObj(executeSmartText(new Request.Builder().url(url).get()
            .header("User-Agent", DESKTOP_UA).header("Referer", "https://gu.qq.com/").build()));
        if (root == null) throw new WanError(WanErrorKind.PARSE, "腾讯分时 JSON 解析失败");
        JsonObject dataRoot = getObj(root, "data");
        JsonObject symNode = dataRoot != null ? getObj(dataRoot, symbol) : null;
        if (symNode == null) throw new WanError(WanErrorKind.SERVER, "腾讯分时未返回标的节点");

        Double qtPrevClose = null;
        JsonObject qtObj = getObj(symNode, "qt");
        JsonArray qtArr = qtObj != null ? getArr(qtObj, symbol) : null;
        if (qtArr != null && qtArr.size() > 4 && qtArr.get(4).isJsonPrimitive()) {
            qtPrevClose = parseDouble(qtArr.get(4).getAsString());
        }

        JsonArray rawDays = getArr(symNode, "data");
        List<JsonObject> dayEntries = new ArrayList<>();
        if (rawDays != null) {
            for (JsonElement e : rawDays) if (e.isJsonObject()) dayEntries.add(e.getAsJsonObject());
        }
        if (dayEntries.isEmpty()) throw new WanError(WanErrorKind.SERVER, "腾讯分时列表为空");
        dayEntries.sort(Comparator.comparing(o -> trimOrEmpty(str(o, "date"))));
        int keep = Math.max(1, days);
        List<JsonObject> selected = dayEntries.size() > keep
            ? dayEntries.subList(dayEntries.size() - keep, dayEntries.size()) : dayEntries;
        double anchorPrevClose = 0.0;
        if (!selected.isEmpty()) {
            Double prec = num(selected.get(0), "prec");
            if (prec != null) anchorPrevClose = prec;
            else if (qtPrevClose != null) anchorPrevClose = qtPrevClose;
            else {
                Double firstP = parseFirstMinutePrice(selected.get(0));
                if (firstP != null) anchorPrevClose = firstP;
            }
        }

        List<StockIntradayPoint> points = new ArrayList<>();
        boolean isMultiDay = selected.size() > 1;
        String code = symbol.length() > 2 ? symbol.substring(2) : "";
        boolean isIdx = isIndexSymbol(symbol, code);
        for (JsonObject dayObj : selected) {
            String rawDate = trimOrEmpty(str(dayObj, "date"));
            String shortDate = rawDate.length() == 8 ? rawDate.substring(4, 6) + "-" + rawDate.substring(6, 8) : rawDate;
            JsonArray lines = getArr(dayObj, "data");
            if (lines == null) continue;
            long prevCumHands = 0L;
            double prevCumAmount = 0.0;
            double runningPws = 0.0;
            long runningHands = 0L;
            for (JsonElement le : lines) {
                if (!le.isJsonPrimitive()) continue;
                String[] tokens = WHITESPACE_REGEX.split(le.getAsString().trim());
                if (tokens.length < 3) continue;
                String hhmm = tokens[0];
                Double pObj = parseDouble(tokens[1]);
                if (pObj == null) continue;
                double price = pObj;
                Double chObj = parseDouble(tokens[2]);
                long cumHands = chObj != null ? chObj.longValue() : 0L;
                double cumAmount = (tokens.length > 3 && parseDouble(tokens[3]) != null) ? parseDouble(tokens[3]) : 0.0;
                long deltaHands = Math.max(0L, cumHands - prevCumHands);
                double deltaAmount = Math.max(0.0, cumAmount - prevCumAmount);
                prevCumHands = cumHands;
                prevCumAmount = cumAmount;
                runningHands += deltaHands;
                runningPws += price * Math.max(1L, deltaHands);
                double vwap;
                if (cumHands > 0L && cumAmount > 0.0 && !isIdx) {
                    double raw = cumAmount / (cumHands * 100.0);
                    vwap = (raw >= price * 0.5 && raw <= price * 1.5) ? raw : price;
                } else if (runningHands > 0L) {
                    vwap = runningPws / runningHands;
                } else {
                    vwap = price;
                }
                String clock = hhmm.length() == 4 ? hhmm.substring(0, 2) + ":" + hhmm.substring(2, 4) : hhmm;
                String label = (isMultiDay && !shortDate.isBlank()) ? shortDate + " " + clock : clock;
                points.add(new StockIntradayPoint(label, price, vwap, deltaHands, deltaAmount));
            }
        }
        if (points.isEmpty()) throw new WanError(WanErrorKind.SERVER, "腾讯分时采样点为空");
        return new StockIntradaySeries(symbol, anchorPrevClose > 0.0 ? anchorPrevClose : points.get(0).price,
            points, days, SOURCE_TENCENT);
    }

    @Nullable
    private static Double parseFirstMinutePrice(JsonObject dayObj) {
        JsonArray arr = getArr(dayObj, "data");
        if (arr == null || arr.isEmpty() || !arr.get(0).isJsonPrimitive()) return null;
        String[] tokens = WHITESPACE_REGEX.split(arr.get(0).getAsString().trim());
        return tokens.length > 1 ? parseDouble(tokens[1]) : null;
    }

    private StockIntradaySeries fetchIntradayViaEastMoney(String symbol, int days) throws WanError {
        HttpUrl url = HttpUrl.get(eastMoneyHisBaseUrl + "/api/qt/stock/trends2/get").newBuilder()
            .addQueryParameter("secid", toEastMoneySecId(symbol))
            .addQueryParameter("ndays", Integer.toString(Math.max(1, Math.min(5, days))))
            .addQueryParameter("iscr", "0")
            .addQueryParameter("fields1", "f1,f2,f3,f4,f5,f6,f7,f8,f9,f10,f11,f12,f13")
            .addQueryParameter("fields2", "f51,f52,f53,f54,f55,f56,f57,f58")
            .addQueryParameter("ut", EAST_MONEY_UT_TOKEN).build();
        JsonObject root = parseJsonObj(executeSmartText(new Request.Builder().url(url).get()
            .header("User-Agent", DESKTOP_UA).header("Referer", "https://quote.eastmoney.com/").build()));
        if (root == null) throw new WanError(WanErrorKind.PARSE, "东方财富分时 JSON 格式异常");
        JsonObject data = getObj(root, "data");
        if (data == null) throw new WanError(WanErrorKind.SERVER, "东方财富分时数据为空");
        double preClose = num(data, "preClose") != null ? num(data, "preClose") : 0.0;
        JsonArray trends = getArr(data, "trends");
        List<StockIntradayPoint> points = new ArrayList<>();
        boolean isMultiDay = days > 1;
        if (trends != null) {
            for (JsonElement e : trends) {
                if (!e.isJsonPrimitive()) continue;
                String[] cols = e.getAsString().split(",");
                if (cols.length < 8) continue;
                String dt = cols[0].trim();
                Double close = positiveOrNull(parseDouble(cols[2]));
                Double avgRaw = parseDouble(cols[7]);
                if (close == null) close = avgRaw;
                if (close == null) continue;
                double avg = (avgRaw != null && avgRaw > 0.0) ? avgRaw : close;
                long vol = parseDouble(cols[5]) != null ? parseDouble(cols[5]).longValue() : 0L;
                double amt = parseDouble(cols[6]) != null ? parseDouble(cols[6]) : 0.0;
                String label = dt.length() >= 16 ? (isMultiDay ? dt.substring(5, 16) : dt.substring(11, 16)) : dt;
                points.add(new StockIntradayPoint(label, close, avg, vol, amt));
            }
        }
        if (points.isEmpty()) throw new WanError(WanErrorKind.SERVER, "东方财富分时点为空");
        return new StockIntradaySeries(symbol, preClose > 0.0 ? preClose : points.get(0).price,
            points, days, SOURCE_EAST_MONEY);
    }

    private StockKlineSeries fetchKlineViaTencent(String baseUrl, String symbol, StockChartPeriod period,
                                                  String tencentPeriod, int count) throws WanError {
        HttpUrl url = HttpUrl.get(baseUrl + "/appstock/app/newfqkline/get").newBuilder()
            .addQueryParameter("param", symbol + "," + tencentPeriod + ",,," + count + ",qfq").build();
        JsonObject root = parseJsonObj(executeSmartText(new Request.Builder().url(url).get()
            .header("User-Agent", DESKTOP_UA).header("Referer", "https://gu.qq.com/").build()));
        if (root == null) throw new WanError(WanErrorKind.PARSE, "腾讯K线 JSON 解析失败");
        Double codeVal = num(root, "code");
        if (codeVal != null && codeVal.intValue() != 0) throw new WanError(WanErrorKind.SERVER, "腾讯K线返回非零状态");
        JsonObject dataRoot = getObj(root, "data");
        JsonObject symNode = dataRoot != null ? getObj(dataRoot, symbol) : null;
        if (symNode == null) throw new WanError(WanErrorKind.SERVER, "腾讯K线未返回标的节点");
        JsonArray rows = getArr(symNode, "qfq" + tencentPeriod);
        if (rows == null) rows = getArr(symNode, tencentPeriod);
        if (rows == null) throw new WanError(WanErrorKind.SERVER, "腾讯K线数组为空");

        List<StockCandleBar> rawBars = new ArrayList<>();
        Double prevClose = null;
        for (JsonElement e : rows) {
            if (!e.isJsonArray()) continue;
            JsonArray row = e.getAsJsonArray();
            if (row.size() < 6) continue;
            String date = trimOrEmpty(elemStr(row.get(0)));
            Double open = parseDouble(elemStr(row.get(1)));
            Double close = parseDouble(elemStr(row.get(2)));
            if (open == null || close == null) continue;
            Double highRaw = parseDouble(elemStr(row.get(3)));
            Double lowRaw = parseDouble(elemStr(row.get(4)));
            double high = highRaw != null ? highRaw : Math.max(open, close);
            double low = lowRaw != null ? lowRaw : Math.min(open, close);
            Double volRaw = parseDouble(elemStr(row.get(5)));
            long vol = volRaw != null ? volRaw.longValue() : 0L;
            Double pct = (prevClose != null && prevClose > 0.0) ? ((close - prevClose) / prevClose) * 100.0 : null;
            prevClose = close;
            double estAmt = ((open + high + low + close) / 4.0) * vol * 100.0;
            rawBars.add(new StockCandleBar(date, open, close, high, low, vol, estAmt, pct, null, null, null, null));
        }
        if (rawBars.isEmpty()) throw new WanError(WanErrorKind.SERVER, "腾讯K线有效条数为 0");
        return new StockKlineSeries(symbol, period, attachMovingAverages(rawBars), SOURCE_TENCENT);
    }

    private StockKlineSeries fetchKlineViaEastMoney(String symbol, StockChartPeriod period, int count) throws WanError {
        String klt = period == StockChartPeriod.KLINE_WEEK ? "102"
            : (period == StockChartPeriod.KLINE_MONTH ? "103" : "101");
        HttpUrl url = HttpUrl.get(eastMoneyHisBaseUrl + "/api/qt/stock/kline/get").newBuilder()
            .addQueryParameter("secid", toEastMoneySecId(symbol))
            .addQueryParameter("klt", klt).addQueryParameter("fqt", "1")
            .addQueryParameter("lmt", Integer.toString(count)).addQueryParameter("end", "20500101")
            .addQueryParameter("fields1", "f1,f2,f3,f4,f5,f6")
            .addQueryParameter("fields2", "f51,f52,f53,f54,f55,f56,f57,f58,f59,f60,f61")
            .addQueryParameter("ut", EAST_MONEY_KLINE_UT_TOKEN).build();
        JsonObject root = parseJsonObj(executeSmartText(new Request.Builder().url(url).get()
            .header("User-Agent", DESKTOP_UA).header("Referer", "https://quote.eastmoney.com/").build()));
        if (root == null) throw new WanError(WanErrorKind.PARSE, "东方财富K线 JSON 格式异常");
        JsonObject data = getObj(root, "data");
        JsonArray klines = data != null ? getArr(data, "klines") : null;
        List<StockCandleBar> rawBars = new ArrayList<>();
        if (klines != null) {
            for (JsonElement e : klines) {
                if (!e.isJsonPrimitive()) continue;
                String[] cols = e.getAsString().split(",");
                if (cols.length < 6) continue;
                Double open = parseDouble(cols[1]);
                Double close = parseDouble(cols[2]);
                if (open == null || close == null) continue;
                Double highRaw = parseDouble(cols[3]);
                Double lowRaw = parseDouble(cols[4]);
                double high = highRaw != null ? highRaw : Math.max(open, close);
                double low = lowRaw != null ? lowRaw : Math.min(open, close);
                long vol = parseDouble(cols[5]) != null ? parseDouble(cols[5]).longValue() : 0L;
                double amt = (cols.length > 6 && parseDouble(cols[6]) != null) ? parseDouble(cols[6]) : 0.0;
                Double pct = cols.length > 8 ? parseDouble(cols[8]) : null;
                Double turnover = cols.length > 10 ? parseDouble(cols[10]) : null;
                rawBars.add(new StockCandleBar(cols[0].trim(), open, close, high, low, vol, amt, pct, turnover, null, null, null));
            }
        }
        if (rawBars.isEmpty()) throw new WanError(WanErrorKind.SERVER, "东方财富K线列表为空");
        return new StockKlineSeries(symbol, period, attachMovingAverages(rawBars), SOURCE_EAST_MONEY);
    }

    @VisibleForTesting
    @NonNull
    public List<StockCandleBar> attachMovingAverages(@NonNull List<StockCandleBar> bars) {
        double sum5 = 0.0, sum10 = 0.0, sum20 = 0.0;
        List<StockCandleBar> out = new ArrayList<>(bars.size());
        for (int i = 0; i < bars.size(); i++) {
            StockCandleBar b = bars.get(i);
            sum5 += b.close; sum10 += b.close; sum20 += b.close;
            if (i >= 5) sum5 -= bars.get(i - 5).close;
            if (i >= 10) sum10 -= bars.get(i - 10).close;
            if (i >= 20) sum20 -= bars.get(i - 20).close;
            out.add(new StockCandleBar(b.date, b.open, b.close, b.high, b.low, b.volumeHands, b.amountYuan,
                b.changePercent, b.turnoverRate,
                i >= 4 ? sum5 / 5.0 : null, i >= 9 ? sum10 / 10.0 : null, i >= 19 ? sum20 / 20.0 : null));
        }
        return out;
    }

    private String executeSmartText(Request request) throws WanError {
        try (Response resp = httpClient.newCall(request).execute()) {
            if (!resp.isSuccessful()) throw WanError.fromStatus(resp.code());
            ResponseBody body = resp.body();
            if (body == null) return "";
            byte[] bytes = body.bytes();
            MediaType ct = body.contentType();
            Charset declared = ct != null ? ct.charset() : null;
            return decodeSmartBytes(bytes, declared);
        } catch (WanError we) {
            throw we;
        } catch (IOException e) {
            throw WanError.network(e.getMessage() != null ? e.getMessage() : "网络连接异常", e);
        }
    }

    @VisibleForTesting
    @NonNull
    public String decodeSmartBytes(@NonNull byte[] bytes, @Nullable Charset declaredCharset) {
        if (bytes.length == 0) return "";
        if (declaredCharset != null) return new String(bytes, declaredCharset);
        CharsetDecoder dec = StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT);
        try {
            return dec.decode(ByteBuffer.wrap(bytes)).toString();
        } catch (Exception e) {
            return new String(bytes, GB18030_CHARSET);
        }
    }

    @VisibleForTesting
    @NonNull
    public String decodeUnicodeEscapes(@NonNull String input) {
        if (!input.contains("\\u")) return input;
        Matcher m = UNICODE_ESCAPE_REGEX.matcher(input);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            try {
                int cp = Integer.parseInt(m.group(1), 16);
                m.appendReplacement(sb, Matcher.quoteReplacement(String.valueOf((char) cp)));
            } catch (Exception e) {
                m.appendReplacement(sb, Matcher.quoteReplacement(m.group(0)));
            }
        }
        m.appendTail(sb);
        return sb.toString();
    }

    @Nullable
    public static String normalizeSymbol(@NonNull String raw) {
        String cleaned = raw.trim().toLowerCase(Locale.ROOT).replace(".", "");
        if (cleaned.length() == 8 && SUPPORTED_MARKETS.contains(cleaned.substring(0, 2)) && isAllDigits(cleaned.substring(2))) {
            return cleaned;
        }
        if (cleaned.length() == 8 && SUPPORTED_MARKETS.contains(cleaned.substring(6)) && isAllDigits(cleaned.substring(0, 6))) {
            return cleaned.substring(6) + cleaned.substring(0, 6);
        }
        if (cleaned.length() == 6 && isAllDigits(cleaned)) {
            String prefix = inferMarketPrefixByCode(cleaned);
            return prefix != null ? prefix + cleaned : null;
        }
        return null;
    }

    @Nullable
    private static StockSearchCandidate inferDirectCodeCandidate(String query) {
        String sym = normalizeSymbol(query);
        if (sym == null) return null;
        String market = sym.substring(0, 2);
        String code = sym.substring(2);
        return new StockSearchCandidate(sym, code, "", "", classifyBoard(market, code, ""), null, null, null);
    }

    @Nullable
    private static String inferMarketPrefixByCode(String code) {
        if (code.startsWith("6") || code.startsWith("5") || code.startsWith("900")) return "sh";
        if (code.startsWith("0") || code.startsWith("3") || code.startsWith("15") || code.startsWith("16")) return "sz";
        if (code.startsWith("4") || code.startsWith("8") || code.startsWith("92")) return "bj";
        return null;
    }

    private static boolean isSupportedTencentSecType(String t) {
        return t.isBlank() || t.startsWith("GP") || t.equals("ZS") || t.equals("ETF") || t.equals("LOF");
    }

    private static StockMarketBoard classifyBoard(String market, String code, String secType) {
        if (secType.equals("ZS") || isIndexSymbol(market + code, code)) return StockMarketBoard.INDEX;
        if (secType.equals("ETF") || (market.equals("sh") && code.startsWith("5")) || (market.equals("sz") && code.startsWith("15"))) {
            return StockMarketBoard.ETF;
        }
        if (market.equals("bj") || code.startsWith("8") || code.startsWith("4") || code.startsWith("92")) return StockMarketBoard.BJ;
        if (market.equals("sh") && code.startsWith("68")) return StockMarketBoard.SH_STAR;
        if (market.equals("sz") && code.startsWith("30")) return StockMarketBoard.SZ_CHINEXT;
        if (market.equals("sz")) return StockMarketBoard.SZ_MAIN;
        return StockMarketBoard.SH_MAIN;
    }

    private static StockMarketBoard classifyBoardFromEastMoney(String market, String code, String secTypeName) {
        if (secTypeName.contains("指数")) return StockMarketBoard.INDEX;
        if (secTypeName.toUpperCase(Locale.ROOT).contains("ETF") || secTypeName.contains("基金")) return StockMarketBoard.ETF;
        return classifyBoard(market, code, "");
    }

    @Nullable
    private static String resolveEastMoneyMarketPrefix(String code, String secTypeName, String mktNum, String quoteId) {
        if (secTypeName.contains("美") || secTypeName.contains("港") || secTypeName.contains("英")) return null;
        if (secTypeName.contains("沪") || quoteId.startsWith("1.") || mktNum.equals("1")) return "sh";
        if (secTypeName.contains("京") || secTypeName.contains("北")) return "bj";
        if (secTypeName.contains("深")) return "sz";
        if (quoteId.startsWith("0.") || mktNum.equals("0")) {
            return (code.startsWith("8") || code.startsWith("4") || code.startsWith("92")) ? "bj" : "sz";
        }
        return inferMarketPrefixByCode(code);
    }

    private static String toEastMoneySecId(String symbol) {
        String prefix = symbol.substring(0, 2).toLowerCase(Locale.ROOT);
        return (prefix.equals("sh") ? "1." : "0.") + symbol.substring(2);
    }

    private static boolean isIndexSymbol(String symbol, String code) {
        String mkt = symbol.length() >= 2 ? symbol.substring(0, 2).toLowerCase(Locale.ROOT) : "";
        return (mkt.equals("sh") && code.startsWith("000"))
            || (mkt.equals("sz") && code.startsWith("399"))
            || (mkt.equals("bj") && code.startsWith("899"));
    }

    private static String formatTencentQuoteTimestamp(String raw) {
        if (raw.length() >= 14 && isAllDigits(raw)) {
            return raw.substring(4, 6) + "-" + raw.substring(6, 8) + " "
                + raw.substring(8, 10) + ":" + raw.substring(10, 12) + ":" + raw.substring(12, 14);
        }
        return raw;
    }

    private static Charset resolveGb18030() {
        try { return Charset.forName("GB18030"); } catch (Exception e) { return Charset.forName("GBK"); }
    }

    private static boolean isAllDigits(String s) {
        if (s.isEmpty()) return false;
        for (int i = 0; i < s.length(); i++) if (!Character.isDigit(s.charAt(i))) return false;
        return true;
    }

    @Nullable private static String extractQuotedPayload(String raw, String prefixVar) {
        int idx = raw.indexOf(prefixVar);
        int from = Math.max(0, idx);
        int first = raw.indexOf('"', from);
        int last = raw.lastIndexOf('"');
        return (first >= 0 && last > first) ? raw.substring(first + 1, last) : null;
    }

    @Nullable private static JsonObject parseJsonObj(String raw) {
        String t = raw.trim();
        if (t.endsWith(";")) t = t.substring(0, t.length() - 1).trim();
        int fb = t.indexOf('{'), lb = t.lastIndexOf('}');
        if (fb >= 0 && lb > fb) t = t.substring(fb, lb + 1);
        try {
            JsonElement e = JsonParser.parseString(t);
            return (e != null && e.isJsonObject()) ? e.getAsJsonObject() : null;
        } catch (Exception ex) { return null; }
    }

    @Nullable private static JsonObject getObj(JsonObject o, String k) {
        return (o.has(k) && o.get(k).isJsonObject()) ? o.getAsJsonObject(k) : null;
    }
    @Nullable private static JsonArray getArr(JsonObject o, String k) {
        return (o.has(k) && o.get(k).isJsonArray()) ? o.getAsJsonArray(k) : null;
    }
    @Nullable private static String str(JsonObject o, String k) {
        return (o.has(k) && o.get(k).isJsonPrimitive()) ? o.get(k).getAsString() : null;
    }
    @Nullable private static String elemStr(JsonElement e) {
        return (e != null && e.isJsonPrimitive()) ? e.getAsString() : null;
    }
    @Nullable private static Double num(JsonObject o, String k) {
        if (!o.has(k) || !o.get(k).isJsonPrimitive()) return null;
        return parseDouble(o.get(k).getAsString());
    }
    private static long numLong(JsonObject o, String k) {
        Double d = num(o, k); return d != null ? d.longValue() : 0L;
    }
    @Nullable private static String at(List<String> list, int i) { return (i >= 0 && i < list.size()) ? list.get(i) : null; }
    @Nullable private static Double doubleAt(List<String> list, int i) { return parseDouble(at(list, i)); }
    @Nullable private static Long longAt(List<String> list, int i) { Double d = doubleAt(list, i); return d != null ? d.longValue() : null; }
    @Nullable private static Double parseDouble(@Nullable String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.isEmpty() || t.equals("-")) return null;
        try { return Double.parseDouble(t); } catch (Exception e) { return null; }
    }
    @Nullable private static Double positiveOrNull(@Nullable Double d) { return (d != null && d > 0.0) ? d : null; }
    private static String trimOrEmpty(@Nullable String s) { return s == null ? "" : s.trim(); }
}

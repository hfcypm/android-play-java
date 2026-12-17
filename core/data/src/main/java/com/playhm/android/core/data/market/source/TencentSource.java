package com.playhm.android.core.data.market.source;

import androidx.annotation.NonNull;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.data.market.MarketJson;
import com.playhm.android.core.data.market.MarketRateLimiter;
import com.playhm.android.core.model.market.*;
import com.playhm.android.core.network.client.RawHttpResult;
import com.playhm.android.core.network.client.WanHttpClient;
import java.nio.charset.Charset;
import java.util.*;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public final class TencentSource {
    public static final String TX_QUOTE_HOST = "https://qt.gtimg.cn";
    public static final String TX_MINUTE_HOST = "https://web.ifzq.gtimg.cn";
    public static final String TX_KLINE_HOST = "https://web.ifzq.gtimg.cn";
    public static final int MAX_CODES_PER_REQUEST = 60;

    private final WanHttpClient http;
    private final MarketRateLimiter rateLimiter;

    @Inject
    public TencentSource(@NonNull WanHttpClient http, @NonNull MarketRateLimiter rateLimiter) {
        this.http = http;
        this.rateLimiter = rateLimiter;
    }

    @NonNull
    public QuoteSnapshot snapshot(@NonNull String code) throws WanError {
        if (!supports(code)) throw WanError.parse("腾讯行情不支持北交所代码 " + code);
        List<QuoteSnapshot> list = snapshots(List.of(code));
        if (list.isEmpty()) throw WanError.parse("腾讯未返回行情: " + code);
        return list.get(0);
    }

    @NonNull
    public List<QuoteSnapshot> snapshots(@NonNull List<String> codes) throws WanError {
        List<String> valid = new ArrayList<>();
        for (String c : codes) if (supports(c)) valid.add(c);
        if (valid.isEmpty()) return Collections.emptyList();
        List<QuoteSnapshot> out = new ArrayList<>();
        for (int i = 0; i < valid.size(); i += MAX_CODES_PER_REQUEST) {
            List<String> chunk = valid.subList(i, Math.min(valid.size(), i + MAX_CODES_PER_REQUEST));
            StringBuilder q = new StringBuilder();
            for (int j = 0; j < chunk.size(); j++) {
                if (j > 0) q.append(',');
                q.append(toTxCode(chunk.get(j)));
            }
            out.addAll(MarketParsers.parseTencentSnapshots(fetchTencent("/q=" + q)));
        }
        return out;
    }

    @NonNull
    public MinuteSeries minute(@NonNull String code, @NonNull String name) throws WanError {
        if (!supports(code)) throw WanError.parse("腾讯分时不含北交所 " + code);
        String tx = toTxCode(code);
        JsonObject root = fetchJson(TX_MINUTE_HOST, "/appstock/app/minute/query?code=" + tx);
        JsonObject data = MarketJson.obj(root, "data");
        JsonObject dataRoot = data != null ? MarketJson.obj(data, tx) : null;
        if (dataRoot == null) throw WanError.parse("腾讯分时 data 为空: " + code);
        JsonObject inner = MarketJson.obj(dataRoot, "data");
        JsonArray lines = inner != null ? MarketJson.arr(inner, "data") : null;
        Double prevClose = MarketJson.num(dataRoot, "prec");
        if (prevClose == null && inner != null) prevClose = MarketJson.num(inner, "prec");
        List<MinutePoint> points = new ArrayList<>();
        if (lines != null) {
            for (JsonElement e : lines) {
                if (e.isJsonPrimitive()) {
                    MinutePoint mp = MarketParsers.parseTencentMinuteLine(e.getAsString());
                    if (mp != null) points.add(mp);
                }
            }
        }
        return new MinuteSeries(EastMoneySource.secIdOf(code), name.isBlank() ? code : name, prevClose, points, 1);
    }

    @NonNull
    public CandleSeries candles(@NonNull String code, @NonNull KPeriod period, @NonNull Adjust adjust, int limit) throws WanError {
        if (!supports(code)) throw WanError.parse("腾讯 K 线不含北交所 " + code);
        if (period.isMinute()) throw WanError.parse("腾讯备源不提供分钟 K（" + period + "）");
        String tx = toTxCode(code);
        String kind = period == KPeriod.WEEK ? "week" : (period == KPeriod.MONTH ? "month" : "day");
        String axis = adjust == Adjust.PRE ? "qfq" : (adjust == Adjust.POST ? "hfq" : "");
        String key = axis.isEmpty() ? kind : axis + kind;
        String path = "/appstock/app/" + (axis.isEmpty() ? "kline" : "fqkline") + "/get?param="
            + tx + "," + kind + ",,," + limit + "," + axis;
        JsonObject root = fetchJson(TX_KLINE_HOST, path);
        JsonObject data = MarketJson.obj(root, "data");
        JsonObject codeData = data != null ? MarketJson.obj(data, tx) : null;
        JsonArray arr = codeData != null ? MarketJson.arr(codeData, key) : null;
        if (arr == null && codeData != null) arr = MarketJson.arr(codeData, kind);
        if (arr == null) return new CandleSeries(EastMoneySource.secIdOf(code), period, adjust, Collections.emptyList());
        List<Candle> candles = new ArrayList<>();
        for (JsonElement el : arr) {
            if (!el.isJsonArray()) continue;
            List<String> row = new ArrayList<>();
            for (JsonElement cell : el.getAsJsonArray()) {
                if (cell.isJsonPrimitive()) row.add(cell.getAsString());
            }
            Candle c = MarketParsers.parseTencentKlineRow(row);
            if (c != null) candles.add(c);
        }
        return new CandleSeries(EastMoneySource.secIdOf(code), period, adjust, candles);
    }

    @NonNull
    public List<Tick> ticks(@NonNull String code, int limit) throws WanError {
        if (!supports(code)) throw WanError.parse("腾讯逐笔不含北交所 " + code);
        String tx = toTxCode(code);
        JsonObject root = fetchJson(TX_MINUTE_HOST, "/appstock/app/getMingxiV2/get?code=" + tx + "&limit=" + limit);
        JsonObject data = MarketJson.obj(root, "data");
        JsonArray list = data != null ? MarketJson.arr(data, "data") : null;
        if (list == null) return Collections.emptyList();
        List<Tick> out = new ArrayList<>();
        for (JsonElement el : list) {
            if (!el.isJsonArray()) continue;
            List<String> v = new ArrayList<>();
            for (JsonElement cell : el.getAsJsonArray()) if (cell.isJsonPrimitive()) v.add(cell.getAsString());
            if (v.size() < 4) continue;
            double price;
            try { price = Double.parseDouble(v.get(1)); } catch (Exception e) { continue; }
            long vol = 0L;
            try { vol = (long) Double.parseDouble(v.get(2)); } catch (Exception ignored) { }
            String d = v.get(3);
            TickSide side = d.contains("买") ? TickSide.BUY : (d.contains("卖") ? TickSide.SELL : TickSide.NEUTRAL);
            String t = v.get(0);
            if (t.length() > 8) t = t.substring(t.length() - 8);
            out.add(new Tick(t, price, vol, side, price * vol * 100.0));
        }
        return out;
    }

    private String fetchTencent(String pathAndQuery) throws WanError {
        rateLimiter.acquire();
        RawHttpResult raw = http.fetchRaw(pathAndQuery, "GET", null, null, TX_QUOTE_HOST, false, 1, 6_000L,
            Map.of("Referer", "https://gu.qq.com/", "User-Agent", EastMoneySource.UA), Charset.forName("GBK"));
        if (!raw.ok) throw WanError.fromStatus(raw.status);
        return raw.text;
    }

    private JsonObject fetchJson(String host, String pathAndQuery) throws WanError {
        rateLimiter.acquire();
        RawHttpResult raw = http.fetchRaw(pathAndQuery, "GET", null, null, host, false, 1, 6_000L,
            Map.of("Referer", "https://gu.qq.com/", "User-Agent", EastMoneySource.UA), null);
        if (!raw.ok) throw WanError.fromStatus(raw.status);
        String text = raw.text.trim();
        if (!text.startsWith("{")) throw WanError.parse("腾讯返回非 JSON: " + (text.length() > 80 ? text.substring(0, 80) : text));
        try {
            JsonElement e = JsonParser.parseString(text);
            if (e != null && e.isJsonObject()) return e.getAsJsonObject();
        } catch (Exception ex) {
            throw WanError.parse("腾讯 JSON 解析失败", ex);
        }
        throw WanError.parse("腾讯 JSON 非对象");
    }

    public static boolean supports(@NonNull String code) {
        return !(code.startsWith("8") || code.startsWith("92") || code.startsWith("4") || code.startsWith("BK"));
    }

    @NonNull
    public static String toTxCode(@NonNull String code) {
        return (code.startsWith("6") || code.startsWith("5") || code.startsWith("9")) ? "sh" + code : "sz" + code;
    }
}

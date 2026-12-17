package com.playhm.android.core.data.market.source;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.playhm.android.core.common.async.Pair;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.data.market.MarketJson;
import com.playhm.android.core.model.market.*;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MarketParsers {
    private static final Pattern QUOTE_REGEX = Pattern.compile("v_([a-z]{2})([0-9]{6})=\"([^\"]*)\"");
    private static final Pattern WHITESPACE_REGEX = Pattern.compile("\\s+");
    private static final int MIN_TENCENT_FIELDS = 49;

    private MarketParsers() { }

    @Nullable
    public static MinutePoint parseTrendLine(@NonNull String line) {
        String[] parts = line.split(",", -1);
        if (parts.length < 8) return null;
        int sp = parts[0].indexOf(' ');
        String rawTime = sp >= 0 ? parts[0].substring(sp + 1) : parts[0];
        String time = rawTime.length() > 5 ? rawTime.substring(0, 5) : rawTime;
        return new MinutePoint(time, dbl(parts[2]), dbl(parts[7]), lng(parts[5]));
    }

    @Nullable
    public static Candle parseKlineLine(@NonNull String line) {
        String[] parts = line.split(",", -1);
        if (parts.length < 7) return null;
        Double open = dbl(parts[1]), close = dbl(parts[2]), high = dbl(parts[3]), low = dbl(parts[4]);
        if (open == null || close == null || high == null || low == null) return null;
        Long vol = lng(parts[5]);
        Double amt = dbl(parts[6]);
        return new Candle(parts[0], open, close, high, low,
            vol != null ? vol : 0L, amt != null ? amt : 0.0,
            parts.length > 8 ? dbl(parts[8]) : null, parts.length > 10 ? dbl(parts[10]) : null);
    }

    @Nullable
    public static Tick parseDetailLine(@NonNull String line) {
        String[] parts = line.split(",", -1);
        if (parts.length < 3) return null;
        Double price = dbl(parts[1]);
        if (price == null) return null;
        long vol = 0L;
        try { vol = Long.parseLong(parts[2].trim()); } catch (Exception ignored) { }
        String dir = parts.length > 3 ? parts[3].trim() : "";
        TickSide side = (dir.equals("2") || dir.equalsIgnoreCase("B")) ? TickSide.BUY
            : ((dir.equals("1") || dir.equalsIgnoreCase("S")) ? TickSide.SELL : TickSide.NEUTRAL);
        return new Tick(parts[0], price, vol, side, price * vol * 100.0);
    }

    @NonNull
    public static List<QuoteSnapshot> parseTencentSnapshots(@NonNull String payload) {
        List<QuoteSnapshot> result = new ArrayList<>();
        Matcher m = QUOTE_REGEX.matcher(payload);
        while (m.find()) {
            String prefix = m.group(1);
            String code = m.group(2);
            String[] f = m.group(3).split("~", -1);
            if (f.length < MIN_TENCENT_FIELDS) continue;
            Double price = fnum(f, 3);
            if (price == null || price <= 0.0) continue;
            String name = f[1].trim();
            if (name.isEmpty()) name = code;
            Double volRaw = fnum(f, 36);
            if (volRaw == null) volRaw = fnum(f, 6);
            Double amtWan = fnum(f, 37);
            Double tCap = fnum(f, 45);
            Double fCap = fnum(f, 44);
            result.add(new QuoteSnapshot(
                secIdOf(code, prefix), code, name, price,
                fnum(f, 4), fnum(f, 5), fnum(f, 33), fnum(f, 34),
                fnum(f, 31), fnum(f, 32),
                volRaw != null ? volRaw.longValue() : null,
                amtWan != null ? amtWan * 10_000.0 : null,
                fnum(f, 38), fnum(f, 43), null, fnum(f, 39), fnum(f, 46),
                tCap != null ? tCap * 100_000_000.0 : null,
                fCap != null ? fCap * 100_000_000.0 : null,
                fnum(f, 47), fnum(f, 48), System.currentTimeMillis()
            ));
        }
        return result;
    }

    @NonNull
    public static String secIdOf(@NonNull String code, @NonNull String txPrefix) {
        return ("sh".equals(txPrefix) ? "1." : "0.") + code;
    }

    @Nullable
    public static Candle parseTencentKlineRow(@NonNull List<String> v) {
        if (v.size() < 6) return null;
        Double open = dbl(v.get(1)), close = dbl(v.get(2));
        if (open == null || close == null) return null;
        Double high = dbl(v.get(3)), low = dbl(v.get(4));
        Long vol = lng(v.get(5));
        Double amtWan = v.size() > 6 ? dbl(v.get(6)) : null;
        return new Candle(v.get(0), open, close, high != null ? high : 0.0, low != null ? low : 0.0,
            vol != null ? vol : 0L, amtWan != null ? amtWan * 10_000.0 : 0.0, null, null);
    }

    @Nullable
    public static MinutePoint parseTencentMinuteLine(@NonNull String line) {
        String[] parts = WHITESPACE_REGEX.split(line.trim());
        if (parts.length < 2) return null;
        Double price = dbl(parts[1]);
        if (price == null || price <= 0.0) return null;
        Double avg = parts.length > 3 ? dbl(parts[3]) : null;
        if (avg != null && avg <= 0.0) avg = null;
        return new MinutePoint(parts[0], price, avg, parts.length > 2 ? lng(parts[2]) : null);
    }

    @NonNull
    public static String encodeFs(@NonNull String fs) {
        return URLEncoder.encode(fs, StandardCharsets.UTF_8);
    }

    @NonNull
    public static QuoteSnapshot parseEmSnapshot(@NonNull JsonObject obj, @NonNull String secId) {
        return parseEmSnapshot(obj, secId, "", 1.0);
    }

    @NonNull
    public static QuoteSnapshot parseEmSnapshot(@NonNull JsonObject obj, @NonNull String secId,
                                                @NonNull String fallbackName, double scale) {
        String name = MarketJson.text(obj, "f14");
        if (name.isBlank()) name = fallbackName;
        Double volRaw = firstNonNull(MarketJson.num(obj, "f47"), MarketJson.num(obj, "f5"));
        return new QuoteSnapshot(
            secId, MarketJson.text(obj, "f12"), name,
            scaledFirst(obj, scale, "f43", "f2"),
            scaledFirst(obj, scale, "f60", "f18"),
            scaledFirst(obj, scale, "f46", "f17"),
            scaledFirst(obj, scale, "f44", "f15"),
            scaledFirst(obj, scale, "f45", "f16"),
            scaledFirst(obj, scale, "f169", "f4"),
            scaledFirst(obj, scale, "f170", "f3"),
            volRaw != null ? volRaw.longValue() : null,
            firstNonNull(MarketJson.num(obj, "f48"), MarketJson.num(obj, "f6")),
            scaledFirst(obj, scale, "f168", "f8"),
            scaledFirst(obj, scale, "f171", "f7"),
            scaledFirst(obj, scale, "f50", "f10"),
            firstNonNull(scaled(obj, scale, "f162"), MarketJson.num(obj, "f115")),
            firstNonNull(scaled(obj, scale, "f167"), MarketJson.num(obj, "f23")),
            scaledFirst(obj, scale, "f116", "f20"),
            scaledFirst(obj, scale, "f117", "f21"),
            null, null,
            MarketJson.epochSecondsToMillis(obj, "f124", System.currentTimeMillis())
        );
    }

    @NonNull
    public static List<BreadthBucket> parseEmBreadthBuckets(@NonNull JsonObject root) throws WanError {
        JsonObject data = MarketJson.obj(root, "data");
        if (data == null) throw WanError.parse("涨跌分布 data 为空");
        JsonElement fenbu = data.get("fenbu");
        if (fenbu == null || fenbu.isJsonNull()) throw WanError.parse("涨跌分布缺 fenbu 字段");
        List<Pair<String, Integer>> raw = new ArrayList<>();
        if (fenbu.isJsonArray()) {
            for (JsonElement el : fenbu.getAsJsonArray()) {
                if (el.isJsonObject()) {
                    for (Map.Entry<String, JsonElement> e : el.getAsJsonObject().entrySet()) {
                        Double c = MarketJson.asDoubleOrNull(e.getValue());
                        if (c != null) raw.add(Pair.of(e.getKey(), c.intValue()));
                    }
                }
            }
        } else if (fenbu.isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : fenbu.getAsJsonObject().entrySet()) {
                Double c = MarketJson.asDoubleOrNull(e.getValue());
                if (c != null) raw.add(Pair.of(e.getKey(), c.intValue()));
            }
        }
        List<BreadthBucket> buckets = new ArrayList<>();
        for (Pair<String, Integer> p : raw) {
            try { buckets.add(new BreadthBucket(Integer.parseInt(p.first.trim()), p.second)); }
            catch (Exception ignored) { }
        }
        buckets.sort(Comparator.comparingInt(b -> b.pct));
        if (buckets.isEmpty()) {
            throw WanError.parse("涨跌分布分桶为空（fenbu 形态=" + fenbu.getClass().getSimpleName() + "）");
        }
        return buckets;
    }

    @Nullable private static Double scaled(JsonObject o, double scale, String k) {
        Double v = MarketJson.num(o, k);
        return v != null ? v * scale : null;
    }
    @Nullable private static Double scaledFirst(JsonObject o, double scale, String k1, String k2) {
        Double a = scaled(o, scale, k1);
        return a != null ? a : scaled(o, scale, k2);
    }
    @Nullable private static Double firstNonNull(@Nullable Double a, @Nullable Double b) { return a != null ? a : b; }
    @Nullable private static Double fnum(String[] f, int idx) { return idx < f.length ? dbl(f[idx]) : null; }
    @Nullable private static Double dbl(@Nullable String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.isEmpty() || t.equals("-")) return null;
        try { return Double.parseDouble(t); } catch (Exception e) { return null; }
    }
    @Nullable private static Long lng(@Nullable String s) { Double d = dbl(s); return d != null ? d.longValue() : null; }
}

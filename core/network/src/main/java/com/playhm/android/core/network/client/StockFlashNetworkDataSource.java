package com.playhm.android.core.network.client;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.playhm.android.core.common.async.Pair;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.error.WanErrorKind;
import com.playhm.android.core.model.StockFlashItem;
import com.playhm.android.core.model.StockFlashPage;
import com.playhm.android.core.network.di.PlainExternalOkHttp;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.inject.Inject;
import javax.inject.Singleton;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

@Singleton
public final class StockFlashNetworkDataSource {
    public static final String SINA_BASE_URL = "https://zhibo.sina.com.cn";
    public static final String EAST_MONEY_BASE_URL = "https://np-weblist.eastmoney.com";
    public static final String SOURCE_SINA = "新浪7×24";
    public static final String SOURCE_EAST_MONEY = "东财快讯";
    private static final String CURSOR_PREFIX_EM = "em:";
    private static final String DESKTOP_UA =
        "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36";

    private static final Pattern BR_REGEX = Pattern.compile("(?i)<br\\s*/?>");
    private static final Pattern P_END_REGEX = Pattern.compile("(?i)</p>");
    private static final Pattern HTML_TAG_REGEX = Pattern.compile("<[^>]+>");
    private static final Pattern MULTI_SPACE_REGEX = Pattern.compile("[ \\t\\x0B\\f\\r]+");
    private static final Pattern MULTI_NL_REGEX = Pattern.compile("\\n{3,}");
    private static final Pattern BRACKET_TITLE_REGEX = Pattern.compile("^【([^】]{2,90})】(.*)$", Pattern.DOTALL);
    private static final List<String> MARKET_MOVING = List.of(
        "央行", "证监会", "沪深", "涨停", "跌停", "降准", "降息", "回购", "增持", "重大"
    );

    private final OkHttpClient httpClient;
    private final String sinaBaseUrl;
    private final String eastMoneyBaseUrl;

    @Inject
    public StockFlashNetworkDataSource(@PlainExternalOkHttp @NonNull OkHttpClient plainHttpClient) {
        this(
            plainHttpClient.newBuilder()
                .followRedirects(true)
                .followSslRedirects(true)
                .connectTimeout(10_000L, TimeUnit.MILLISECONDS)
                .readTimeout(12_000L, TimeUnit.MILLISECONDS)
                .build(),
            SINA_BASE_URL,
            EAST_MONEY_BASE_URL
        );
    }

    @VisibleForTesting
    public StockFlashNetworkDataSource(@NonNull OkHttpClient httpClient, @NonNull String sinaBaseUrl, @NonNull String eastMoneyBaseUrl) {
        this.httpClient = httpClient;
        this.sinaBaseUrl = sinaBaseUrl;
        this.eastMoneyBaseUrl = eastMoneyBaseUrl;
    }

    @NonNull
    public StockFlashPage fetchFlashPage(int page, @NonNull String cursor, int pageSize) throws WanError {
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, Math.min(100, pageSize));
        if (cursor.startsWith(CURSOR_PREFIX_EM)) {
            return fetchFromEastMoney(safePage, cursor.substring(CURSOR_PREFIX_EM.length()), safeSize);
        }
        Throwable primaryErr = null;
        try {
            StockFlashPage primary = fetchFromSina(safePage, safeSize);
            if (!primary.items.isEmpty()) return primary;
        } catch (CancellationException ce) {
            throw ce;
        } catch (Throwable t) {
            primaryErr = t;
        }
        try {
            return fetchFromEastMoney(safePage, "", safeSize);
        } catch (CancellationException ce) {
            throw ce;
        } catch (Throwable fallbackErr) {
            Throwable root = primaryErr != null ? primaryErr : fallbackErr;
            if (root instanceof WanError we) throw we;
            String msg = root.getMessage();
            throw new WanError(WanErrorKind.NETWORK, -1, msg != null ? msg : "7x24 flash news upstream unreachable", root);
        }
    }

    private StockFlashPage fetchFromSina(int page, int pageSize) throws WanError {
        HttpUrl url = HttpUrl.get(sinaBaseUrl).newBuilder()
            .addPathSegments("api/zhibo/feed")
            .addQueryParameter("page", Integer.toString(page))
            .addQueryParameter("page_size", Integer.toString(pageSize))
            .addQueryParameter("zhibo_id", "152")
            .addQueryParameter("tag_id", "10")
            .addQueryParameter("dire", "f")
            .addQueryParameter("dpc", "1")
            .build();
        Request req = new Request.Builder()
            .url(url)
            .header("User-Agent", DESKTOP_UA)
            .header("Referer", "https://finance.sina.com.cn/7x24/?tag=10")
            .header("Accept", "application/json, text/javascript, */*; q=0.01")
            .get()
            .build();
        return parseSinaFeedPayload(executeGet(req), page, pageSize);
    }

    private StockFlashPage fetchFromEastMoney(int page, String sortEnd, int pageSize) throws WanError {
        HttpUrl url = HttpUrl.get(eastMoneyBaseUrl).newBuilder()
            .addPathSegments("comm/web/getFastNewsList")
            .addQueryParameter("client", "web")
            .addQueryParameter("biz", "web_724")
            .addQueryParameter("fastColumn", "102")
            .addQueryParameter("sortEnd", sortEnd)
            .addQueryParameter("pageSize", Integer.toString(pageSize))
            .addQueryParameter("req_trace", UUID.randomUUID().toString().replace("-", ""))
            .build();
        Request req = new Request.Builder()
            .url(url)
            .header("User-Agent", DESKTOP_UA)
            .header("Referer", "https://kuaixun.eastmoney.com/")
            .header("Accept", "application/json, text/plain, */*")
            .get()
            .build();
        return parseEastMoneyPayload(executeGet(req), page, pageSize);
    }

    private String executeGet(Request request) throws WanError {
        try (Response resp = httpClient.newCall(request).execute()) {
            if (!resp.isSuccessful()) throw WanError.fromStatus(resp.code());
            ResponseBody body = resp.body();
            return body != null ? body.string() : "";
        } catch (WanError we) {
            throw we;
        } catch (IOException e) {
            throw new WanError(WanErrorKind.NETWORK, -1, e.getMessage() != null ? e.getMessage() : "Network error", e);
        }
    }

    @VisibleForTesting
    @NonNull
    public static String unwrapJsonOrJsonp(@NonNull String raw) {
        String trimmed = raw.trim();
        if (trimmed.endsWith(";")) trimmed = trimmed.substring(0, trimmed.length() - 1).trim();
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) return trimmed;
        int open = trimmed.indexOf('(');
        int close = trimmed.lastIndexOf(')');
        if (open >= 1 && close > open) return trimmed.substring(open + 1, close).trim();
        return trimmed;
    }

    @VisibleForTesting
    @NonNull
    public static String cleanPlainText(@NonNull String raw) {
        if (raw.isBlank()) return "";
        String s = BR_REGEX.matcher(raw).replaceAll("\n");
        s = P_END_REGEX.matcher(s).replaceAll("\n\n");
        s = HTML_TAG_REGEX.matcher(s).replaceAll("")
            .replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<")
            .replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'");
        String[] lines = s.split("\n", -1);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) sb.append('\n');
            sb.append(MULTI_SPACE_REGEX.matcher(lines[i]).replaceAll(" ").trim());
        }
        return MULTI_NL_REGEX.matcher(sb.toString()).replaceAll("\n\n").trim();
    }

    @VisibleForTesting
    @NonNull
    public static Pair<String, String> extractTitleAndContent(@NonNull String explicitTitle, @NonNull String rawBody) {
        String cleanTitle = cleanPlainText(explicitTitle);
        if (cleanTitle.startsWith("【") && cleanTitle.endsWith("】") && cleanTitle.length() >= 2) {
            cleanTitle = cleanTitle.substring(1, cleanTitle.length() - 1).trim();
        }
        String cleanBody = cleanPlainText(rawBody);
        if (!cleanTitle.isEmpty() && !cleanBody.isEmpty()) {
            String prefix = "【" + cleanTitle + "】";
            String rest = cleanBody.startsWith(prefix) ? cleanBody.substring(prefix.length()).trim() : cleanBody;
            return Pair.of(cleanTitle, rest.isEmpty() ? cleanBody : rest);
        }
        String candidate = cleanBody.isEmpty() ? cleanTitle : cleanBody;
        Matcher m = BRACKET_TITLE_REGEX.matcher(candidate);
        if (m.find()) {
            String head = m.group(1).trim();
            String rest = m.group(2).trim();
            return Pair.of(head, rest.isEmpty() ? candidate : rest);
        }
        int end = -1;
        for (char c : new char[] { '。', '！', '？', '；', '\n' }) {
            int idx = candidate.indexOf(c);
            if (idx >= 0 && (end < 0 || idx < end)) end = idx;
        }
        String derived;
        if (end >= 6 && end <= 58) derived = candidate.substring(0, end).trim();
        else if (candidate.length() > 46) derived = candidate.substring(0, 44).trim() + "…";
        else derived = candidate;
        return Pair.of(derived, candidate);
    }

    @VisibleForTesting
    @NonNull
    public static StockFlashPage parseSinaFeedPayload(@NonNull String rawPayload, int page, int pageSize) throws WanError {
        JsonObject root = parseObj(rawPayload, "Invalid Sina JSON root");
        JsonObject result = obj(root, "result", "Missing Sina result object");
        JsonObject data = obj(result, "data", "Missing Sina data object");
        JsonObject feed = obj(data, "feed", "Missing Sina feed object");
        JsonArray list = feed.has("list") && feed.get("list").isJsonArray() ? feed.getAsJsonArray("list") : new JsonArray();
        List<StockFlashItem> items = new ArrayList<>();
        for (JsonElement elem : list) {
            if (!elem.isJsonObject()) continue;
            JsonObject o = elem.getAsJsonObject();
            String id = str(o, "id");
            String richText = str(o, "rich_text");
            if (id.isBlank() || richText.isBlank()) continue;
            Pair<String, String> tc = extractTitleAndContent("", richText);
            if (tc.first.isBlank() && tc.second.isBlank()) continue;
            Set<String> tagSet = new LinkedHashSet<>();
            if (o.has("tag") && o.get("tag").isJsonArray()) {
                for (JsonElement te : o.getAsJsonArray("tag")) {
                    if (te.isJsonObject()) {
                        String tn = str(te.getAsJsonObject(), "name");
                        if (!tn.isBlank()) tagSet.add(tn);
                    }
                }
            }
            List<String> tags = tagSet.isEmpty() ? List.of("A股快讯") : new ArrayList<>(tagSet);
            boolean focus = intVal(o, "is_focus") == 1 || isMarketMovingHeadline(tc.first);
            if (!focus) {
                for (String t : tags) {
                    if (t.contains("焦点") || t.contains("重磅") || t.contains("公告")) { focus = true; break; }
                }
            }
            items.add(new StockFlashItem("sina_" + id, tc.first, tc.second, str(o, "create_time"),
                SOURCE_SINA, tags, str(o, "docurl"), focus));
        }
        int totalPage = 0;
        if (feed.has("page_info") && feed.get("page_info").isJsonObject()) {
            totalPage = intVal(feed.getAsJsonObject("page_info"), "totalPage");
        }
        boolean hasMore = totalPage > 0 ? (page < totalPage && !items.isEmpty()) : items.size() >= pageSize;
        return new StockFlashPage(items, page + 1, "", hasMore, SOURCE_SINA);
    }

    @VisibleForTesting
    @NonNull
    public static StockFlashPage parseEastMoneyPayload(@NonNull String rawPayload, int page, int pageSize) throws WanError {
        JsonObject root = parseObj(rawPayload, "Invalid EastMoney JSON root");
        JsonObject data = obj(root, "data", "Missing EastMoney data object");
        JsonArray list = data.has("fastNewsList") && data.get("fastNewsList").isJsonArray()
            ? data.getAsJsonArray("fastNewsList") : new JsonArray();
        List<StockFlashItem> items = new ArrayList<>();
        String lastSort = "";
        for (JsonElement elem : list) {
            if (!elem.isJsonObject()) continue;
            JsonObject o = elem.getAsJsonObject();
            String code = str(o, "code");
            if (code.isBlank()) continue;
            Pair<String, String> tc = extractTitleAndContent(str(o, "title"), str(o, "summary"));
            if (tc.first.isBlank() && tc.second.isBlank()) continue;
            String realSort = str(o, "realSort");
            if (!realSort.isBlank()) lastSort = realSort;
            List<String> stockCodes = new ArrayList<>();
            if (o.has("stockList") && o.get("stockList").isJsonArray()) {
                for (JsonElement se : o.getAsJsonArray("stockList")) {
                    if (se.isJsonPrimitive()) {
                        String rawCode = se.getAsString();
                        int dot = rawCode.indexOf('.');
                        String c = dot >= 0 ? rawCode.substring(dot + 1) : rawCode;
                        if (!c.isBlank() && stockCodes.size() < 3) stockCodes.add(c);
                    }
                }
            }
            boolean important = intVal(o, "titleColor") != 0 || isMarketMovingHeadline(tc.first);
            items.add(new StockFlashItem("em_" + code, tc.first, tc.second, str(o, "showTime"),
                SOURCE_EAST_MONEY, stockCodes.isEmpty() ? List.of("7×24快讯") : stockCodes,
                "https://finance.eastmoney.com/a/" + code + ".html", important));
        }
        String nextCursor = lastSort.isBlank() ? "" : CURSOR_PREFIX_EM + lastSort;
        boolean hasMore = items.size() >= pageSize && !nextCursor.isBlank();
        return new StockFlashPage(items, page + 1, nextCursor, hasMore, SOURCE_EAST_MONEY);
    }

    private static boolean isMarketMovingHeadline(String title) {
        for (String kw : MARKET_MOVING) if (title.contains(kw)) return true;
        return false;
    }

    private static JsonObject parseObj(String raw, String err) throws WanError {
        try {
            JsonElement e = JsonParser.parseString(unwrapJsonOrJsonp(raw));
            if (e != null && e.isJsonObject()) return e.getAsJsonObject();
        } catch (Exception ex) {
            throw new WanError(WanErrorKind.PARSE, -1, err, ex);
        }
        throw new WanError(WanErrorKind.PARSE, -1, err);
    }

    private static JsonObject obj(JsonObject parent, String key, String err) throws WanError {
        if (parent.has(key) && parent.get(key).isJsonObject()) return parent.getAsJsonObject(key);
        throw new WanError(WanErrorKind.PARSE, -1, err);
    }

    private static String str(JsonObject o, String key) {
        return (o.has(key) && o.get(key).isJsonPrimitive()) ? o.get(key).getAsString().trim() : "";
    }

    private static int intVal(JsonObject o, String key) {
        if (!o.has(key) || !o.get(key).isJsonPrimitive()) return 0;
        try { return o.get(key).getAsInt(); } catch (Exception ignored) { }
        try { return Integer.parseInt(o.get(key).getAsString().trim()); } catch (Exception ignored) { }
        return 0;
    }
}

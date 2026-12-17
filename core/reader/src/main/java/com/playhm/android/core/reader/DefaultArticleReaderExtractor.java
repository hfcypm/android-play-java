package com.playhm.android.core.reader;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.playhm.android.core.common.async.Pair;
import com.playhm.android.core.common.clock.Clock;
import com.playhm.android.core.common.url.UrlPolicy;
import com.playhm.android.core.database.dao.ApiCacheDao;
import com.playhm.android.core.database.entity.ApiCacheEntity;
import com.playhm.android.core.network.di.PlainExternalOkHttp;
import java.io.IOException;
import java.lang.reflect.Type;
import java.net.InetAddress;
import java.net.URI;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CancellationException;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import javax.inject.Singleton;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.Buffer;
import okio.BufferedSource;
import timber.log.Timber;

@Singleton
public final class DefaultArticleReaderExtractor implements ArticleReaderExtractor {
    public static final int MAX_REDIRECTS = 5;
    public static final long READER_TIMEOUT_MS = 15_000L;
    public static final long READER_MAX_HTML_BYTES = 3L * 1024L * 1024L;
    public static final long READER_CACHE_TTL_MS = 60L * 60L * 1_000L;
    public static final String READER_CACHE_TAG = "reader";
    private static final String BROWSER_UA =
        "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36";
    private static final Type NODE_LIST_TYPE = new TypeToken<List<ReaderNode>>() { }.getType();

    private final OkHttpClient okHttpClient;
    private final ApiCacheDao apiCacheDao;
    private final Gson gson;
    private final Clock clock;
    @VisibleForTesting public DnsResolver dnsResolver = DnsResolver.SYSTEM;
    @VisibleForTesting public List<String> allowedHosts = UrlPolicy.DEFAULT_READER_ALLOWED_HOSTS;

    @Inject
    public DefaultArticleReaderExtractor(
        @PlainExternalOkHttp @NonNull OkHttpClient okHttpClient,
        @NonNull ApiCacheDao apiCacheDao,
        @NonNull Gson gson,
        @NonNull Clock clock
    ) {
        this.okHttpClient = okHttpClient;
        this.apiCacheDao = apiCacheDao;
        this.gson = gson;
        this.clock = clock;
    }

    @NonNull
    @Override
    public ReaderExtractResult extractArticle(@NonNull String url, boolean forceRefresh) {
        URI target = UrlPolicy.parseExternalUrl(url);
        if (target == null) return new ReaderExtractResult.Fallback("invalid url");
        String host = target.getHost();
        if (host == null) return new ReaderExtractResult.Fallback("missing host");
        if (!UrlPolicy.isReaderHostAllowed(host, allowedHosts)) {
            return new ReaderExtractResult.Fallback("host not allowlisted: " + host);
        }

        String normalizedUrl = target.toASCIIString();
        String cacheKey = "reader:" + normalizedUrl;
        long now = clock.nowMillis();
        if (!forceRefresh) {
            try {
                ApiCacheEntity cached = apiCacheDao.getByKey(cacheKey);
                if (cached != null && cached.isFresh(now)) {
                    List<ReaderNode> decoded = gson.fromJson(cached.payloadJson, NODE_LIST_TYPE);
                    if (decoded != null && !decoded.isEmpty()) return new ReaderExtractResult.Success(decoded);
                }
            } catch (Exception ignored) { }
        }

        try {
            Pair<String, String> fetched = fetchHtmlSafely(target);
            List<ReaderNode> nodes = ReaderSanitizer.extractFromHtml(fetched.first, fetched.second);
            if (nodes == null) return new ReaderExtractResult.Fallback("content too short");
            try {
                apiCacheDao.upsert(new ApiCacheEntity(
                    cacheKey, READER_CACHE_TAG, gson.toJson(nodes, NODE_LIST_TYPE),
                    clock.nowMillis(), READER_CACHE_TTL_MS
                ));
            } catch (Exception ignored) { }
            Timber.tag("wan.reader").i("{\"event\":\"reader.ok\",\"host\":\"%s\",\"nodes\":%d}", host, nodes.size());
            return new ReaderExtractResult.Success(nodes);
        } catch (CancellationException ce) {
            throw ce;
        } catch (Throwable t) {
            String reason = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
            Timber.tag("wan.reader").w("{\"event\":\"reader.fail\",\"host\":\"%s\",\"reason\":\"%s\"}", host, reason);
            return new ReaderExtractResult.Fallback(t.getMessage() != null ? t.getMessage() : "reader failed");
        }
    }

    private Pair<String, String> fetchHtmlSafely(URI initialTarget) throws IOException {
        long deadline = clock.nowMillis() + READER_TIMEOUT_MS;
        URI current = initialTarget;
        for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
            String host = current.getHost();
            if (host == null) throw new IOException("missing host");
            assertPublicHost(host);
            long remaining = deadline - clock.nowMillis();
            if (remaining <= 0L) throw new IOException("timeout");

            Request req = new Request.Builder()
                .url(current.toASCIIString())
                .header("User-Agent", BROWSER_UA)
                .header("Accept", "text/html,application/xhtml+xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                .header("Referer", current.getScheme() + "://" + current.getAuthority() + "/")
                .get().build();
            OkHttpClient callClient = okHttpClient.newBuilder().callTimeout(remaining, TimeUnit.MILLISECONDS).build();
            try (Response resp = callClient.newCall(req).execute()) {
                int code = resp.code();
                if (code >= 300 && code <= 399) {
                    String location = resp.header("Location");
                    if (location == null) throw new IOException("redirect without location");
                    URI resolved;
                    try { resolved = current.resolve(location); }
                    catch (Exception e) { throw new IOException("invalid redirect location"); }
                    URI nextTarget = UrlPolicy.parseExternalUrl(resolved.toASCIIString());
                    if (nextTarget == null) throw new IOException("redirect to blocked url");
                    String nextHost = nextTarget.getHost();
                    if (nextHost == null) throw new IOException("redirect missing host");
                    if (!UrlPolicy.isReaderHostAllowed(nextHost, allowedHosts)) {
                        throw new IOException("redirect to a non-allowlisted host: " + nextHost);
                    }
                    current = nextTarget;
                    continue;
                }
                if (!resp.isSuccessful()) throw new IOException("HTTP " + code);
                String ct = resp.header("Content-Type");
                if (ct == null || !ct.toLowerCase(Locale.ROOT).contains("html")) {
                    throw new IOException("not html: " + (ct == null ? "" : ct));
                }
                return Pair.of(readHtmlWithCap(resp, READER_MAX_HTML_BYTES), current.toASCIIString());
            }
        }
        throw new IOException("too many redirects");
    }

    private void assertPublicHost(String hostname) throws IOException {
        if (UrlPolicy.isBlockedHostname(hostname)) throw new IOException("blocked host: " + hostname);
        if (UrlPolicy.isIpv4(hostname) || UrlPolicy.isIpv6(hostname)) return;
        List<InetAddress> records;
        try { records = dnsResolver.resolveAll(hostname); }
        catch (Exception e) { throw new IOException("dns lookup failed: " + hostname, e); }
        if (records.isEmpty()) throw new IOException("host resolves to a non-public address: " + hostname);
        for (InetAddress addr : records) {
            if (UrlPolicy.isPrivateInetAddress(addr)) {
                throw new IOException("host resolves to a non-public address: " + hostname);
            }
        }
    }

    private String readHtmlWithCap(Response response, long maxBytes) throws IOException {
        ResponseBody body = response.body();
        if (body == null) return "";
        if (body.contentLength() > maxBytes) throw new IOException("document too large");
        BufferedSource source = body.source();
        Buffer buffer = new Buffer();
        long total = 0L;
        while (true) {
            long read = source.read(buffer, 8_192L);
            if (read == -1L) break;
            total += read;
            if (total > maxBytes) {
                buffer.clear();
                throw new IOException("document too large");
            }
        }
        Charset cs = body.contentType() != null ? body.contentType().charset(StandardCharsets.UTF_8) : StandardCharsets.UTF_8;
        if (cs == null) cs = StandardCharsets.UTF_8;
        return buffer.readString(cs);
    }
}

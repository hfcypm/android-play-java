package com.playhm.android.core.reader;

import static org.junit.Assert.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.gson.Gson;
import com.playhm.android.core.common.clock.Clock;
import com.playhm.android.core.database.dao.ApiCacheDao;
import com.playhm.android.core.database.entity.ApiCacheEntity;
import java.net.InetAddress;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class ArticleReaderSmokeTest {
    private static final class MemoryCacheDao implements ApiCacheDao {
        final Map<String, ApiCacheEntity> entries = new HashMap<>();
        @Nullable @Override public ApiCacheEntity getByKey(@NonNull String k) { return entries.get(k); }
        @Override public void upsert(@NonNull ApiCacheEntity e) { entries.put(e.cacheKey, e); }
        @Override public void evictByKey(@NonNull String k) { entries.remove(k); }
        @Override public void evictByTag(@NonNull String t) { entries.values().removeIf(v -> t.equals(v.tag)); }
        @Override public void pruneExpired(long n, long m) { }
    }

    private MockWebServer server;
    private MemoryCacheDao cacheDao;

    @Before public void setUp() throws Exception {
        server = new MockWebServer(); server.start(); cacheDao = new MemoryCacheDao();
    }
    @After public void tearDown() throws Exception { server.shutdown(); }

    private DefaultArticleReaderExtractor createExtractor(DnsResolver resolver) throws Exception {
        InetAddress loopback = InetAddress.getByName("127.0.0.1");
        OkHttpClient okHttp = new OkHttpClient.Builder()
            .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false)
            .dns(hostname -> List.of(loopback)).build();
        DefaultArticleReaderExtractor ext = new DefaultArticleReaderExtractor(okHttp, cacheDao, new Gson(), Clock.SYSTEM);
        ext.dnsResolver = resolver;
        return ext;
    }

    @Test
    public void smokeExtractsCachesAndBlocksSsrfRedirect() throws Exception {
        InetAddress publicIp = InetAddress.getByName("93.184.216.34");
        InetAddress privateIp = InetAddress.getByName("169.254.169.254");
        int port = server.getPort();
        DefaultArticleReaderExtractor ext = createExtractor(host ->
            "metadata.wanandroid.com".equals(host) ? List.of(privateIp) : List.of(publicIp)
        );
        String para = "Clean Architecture on Android with Java + XML ViewBinding keeps UI fast and testable. ".repeat(5);
        server.enqueue(new MockResponse().setResponseCode(200)
            .addHeader("Content-Type", "text/html; charset=utf-8")
            .setBody("<html><body><article><h1>PlayHM Reader Smoke</h1><script>alert('xss')</script><p>" + para + "</p></article></body></html>"));
        String url = "http://www.wanandroid.com:" + port + "/blog/show/100";
        assertTrue(ext.extractArticle(url, false) instanceof ReaderExtractResult.Success);
        assertEquals(1, server.getRequestCount());
        assertTrue(ext.extractArticle(url, false) instanceof ReaderExtractResult.Success);
        assertEquals(1, server.getRequestCount());

        server.enqueue(new MockResponse().setResponseCode(302)
            .addHeader("Location", "http://metadata.wanandroid.com:" + port + "/latest/meta-data"));
        assertTrue(ext.extractArticle("http://www.wanandroid.com:" + port + "/redirect-ssrf", true) instanceof ReaderExtractResult.Fallback);
        assertEquals(2, server.getRequestCount());
    }
}

package com.playhm.android.core.network.smoke;

import static org.junit.Assert.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.common.async.MutableStateHolder;
import com.playhm.android.core.common.async.StateHolder;
import com.playhm.android.core.common.clock.Clock;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.error.WanErrorKind;
import com.playhm.android.core.datastore.PlayHmPreferencesDataSource;
import com.playhm.android.core.model.*;
import com.playhm.android.core.network.client.WanHttpClient;
import com.playhm.android.core.network.dto.WanDtos;
import com.playhm.android.core.network.dto.WanJsonAdapters;
import com.playhm.android.core.network.interceptor.RequestTraceInterceptor;
import com.playhm.android.core.network.interceptor.WanSessionCookieInterceptor;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class WanHttpClientSmokeTest {
    private static final class InMemoryPrefs implements PlayHmPreferencesDataSource {
        private final MutableStateHolder<UserSettings> s = new MutableStateHolder<>(new UserSettings());
        private final MutableStateHolder<String> c = new MutableStateHolder<>(null);
        @NonNull @Override public StateHolder<UserSettings> getUserSettings() { return s; }
        @NonNull @Override public StateHolder<String> getSessionCookieJarStream() { return c; }
        @Nullable @Override public String getSessionCookieJar() { return c.getValue(); }
        @Override public void setSessionCookieJar(@Nullable String jar) { c.setValue(jar); }
        @Override public void clearSessionCookieJar() { c.setValue(null); }
        @Override public void setThemeMode(@NonNull ThemeMode m) { }
        @Override public void setLanguageMode(@NonNull LanguageMode m) { }
        @Override public void setSkin(@NonNull AppSkin m) { }
        @Override public void setReaderFontRatio(@NonNull ReaderFontRatio m) { }
        @Override public void setQuoteColorScheme(@NonNull QuoteColorScheme m) { }
        @Override public void setLabToolOrder(@NonNull List<String> o) { }
    }

    private MockWebServer server;
    private InMemoryPrefs prefs;
    private WanHttpClient client;

    @Before
    public void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        prefs = new InMemoryPrefs();
        OkHttpClient okHttp = new OkHttpClient.Builder()
            .retryOnConnectionFailure(false)
            .addInterceptor(new RequestTraceInterceptor())
            .addInterceptor(new WanSessionCookieInterceptor(prefs, new com.playhm.android.core.common.session.SessionFence()))
            .build();
        client = new WanHttpClient(okHttp, WanJsonAdapters.createGson(), server.url("/").toString(),
            Clock.SYSTEM, WanHttpClient.MAX_UPSTREAM_BYTES, WanHttpClient.TOTAL_TIMEOUT_MS,
            WanHttpClient.MAX_RETRIES, 10L, 5L);
    }

    @After
    public void tearDown() throws Exception { server.shutdown(); }

    @Test
    public void smokeLoginPersistsPublicStripsSessionSendsLogoutClears() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(200)
            .addHeader("Content-Type", "application/json; charset=utf-8")
            .addHeader("Set-Cookie", "loginUserName=playhm; Path=/; HttpOnly")
            .addHeader("Set-Cookie", "token_pass=tok_abc123; Path=/; Secure")
            .setBody("{\"errorCode\":0,\"errorMsg\":\"\",\"data\":{\"id\":9,\"username\":\"playhm\",\"nickname\":\"PlayHM\"}}"));
        WanDtos.UserDto user = client.requestData(WanDtos.UserDto.class, "/user/login", "POST",
            Map.of("username", "playhm", "password", "123456"));
        assertEquals("playhm", user.username);
        assertNotNull(prefs.getSessionCookieJar());
        assertTrue(prefs.getSessionCookieJar().contains("token_pass=tok_abc123"));
        RecordedRequest loginReq = server.takeRequest();
        assertEquals("POST", loginReq.getMethod());
        assertNotNull(loginReq.getHeader(RequestTraceInterceptor.HEADER_REQUEST_ID));

        server.enqueue(new MockResponse().setResponseCode(200)
            .addHeader("Content-Type", "application/json")
            .setBody("{\"errorCode\":0,\"errorMsg\":\"\",\"data\":{\"curPage\":1,\"datas\":[{\"id\":101,\"title\":\"Smoke Article\",\"link\":\"https://www.wanandroid.com/a\"}],\"over\":true,\"total\":1}}"));
        WanDtos.ArticlePageDto page = client.requestData(WanDtos.ArticlePageDto.class, "/article/list/0/json");
        assertEquals(1, page.datas.size());
        assertNull(server.takeRequest().getHeader("Cookie"));

        server.enqueue(new MockResponse().setResponseCode(200)
            .addHeader("Content-Type", "application/json")
            .setBody("{\"errorCode\":0,\"errorMsg\":\"\",\"data\":{\"curPage\":1,\"datas\":[],\"over\":true,\"total\":0}}"));
        client.requestEnvelope("/lg/collect/list/0/json", "GET", null, Collections.emptySet());
        String sent = server.takeRequest().getHeader("Cookie");
        assertNotNull(sent);
        assertTrue(sent.contains("loginUserName=playhm"));
        assertTrue(sent.contains("token_pass=tok_abc123"));

        server.enqueue(new MockResponse().setResponseCode(200)
            .addHeader("Content-Type", "application/json")
            .addHeader("Set-Cookie", "loginUserName=; Path=/")
            .addHeader("Set-Cookie", "token_pass=; Path=/")
            .setBody("{\"errorCode\":0,\"errorMsg\":\"\",\"data\":null}"));
        client.requestEnvelope("/user/logout/json", "GET", null, Collections.emptySet());
        assertNull(prefs.getSessionCookieJar());
    }

    @Test
    public void smokeBlocksDisallowedPathsAndNormalizesBusinessError() {
        try {
            client.fetchRaw("/admin/internal/secret");
            fail("Expected WanError");
        } catch (WanError e) {
            assertEquals(WanErrorKind.CLIENT, e.kind);
        }
        assertEquals(0, server.getRequestCount());

        server.enqueue(new MockResponse().setResponseCode(200)
            .addHeader("Content-Type", "application/json")
            .setBody("{\"errorCode\":-1001,\"errorMsg\":\"请先登录！\",\"data\":null}"));
        try {
            client.requestEnvelope("/lg/collect/100/json", "POST", null, Collections.emptySet());
            fail("Expected WanError");
        } catch (WanError e) {
            assertEquals(WanErrorKind.BUSINESS, e.kind);
            assertEquals(-1001, e.code);
            assertFalse(e.isRetryable());
        }
    }
}

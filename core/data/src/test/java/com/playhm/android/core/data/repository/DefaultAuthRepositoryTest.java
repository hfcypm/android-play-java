package com.playhm.android.core.data.repository;

import static org.junit.Assert.*;

import com.playhm.android.core.common.async.MutableStateHolder;
import com.playhm.android.core.common.async.PlayHmExecutors;
import com.playhm.android.core.common.async.StateHolder;
import com.playhm.android.core.common.clock.Clock;
import com.playhm.android.core.common.session.SessionFence;
import com.playhm.android.core.datastore.PlayHmPreferencesDataSource;
import com.playhm.android.core.domain.repository.AuthSessionState;
import com.playhm.android.core.model.*;
import com.playhm.android.core.network.client.WanHttpClient;
import com.playhm.android.core.network.dto.WanJsonAdapters;
import com.playhm.android.core.network.interceptor.WanSessionCookieInterceptor;
import com.playhm.android.core.network.policy.WanEndpoints;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.Function;
import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class DefaultAuthRepositoryTest {
    private static final String A_COOKIE = "token_pass=session-a";
    private static final String B_COOKIE = "token_pass=session-b";
    private static final String EXPIRED = "token_pass=; Path=/";
    private static final int WAIT_SECONDS = 5;

    private MockWebServer server;
    private ExecutorService workers;
    private InMemoryPrefs prefs;
    private DefaultAuthRepository auth;

    @Before public void setUp() throws Exception {
        prefs = new InMemoryPrefs();
        workers = Executors.newFixedThreadPool(2);
        server = new MockWebServer();
        server.start();
        SessionFence fence = new SessionFence();
        OkHttpClient okHttp = new OkHttpClient.Builder()
            .addInterceptor(new WanSessionCookieInterceptor(prefs, fence)).build();
        WanHttpClient http = new WanHttpClient(okHttp, WanJsonAdapters.createGson(), server.url("/").toString(),
            Clock.SYSTEM, WanHttpClient.MAX_UPSTREAM_BYTES, WanHttpClient.TOTAL_TIMEOUT_MS, 0, 0, 0);
        auth = new DefaultAuthRepository(http, prefs, PlayHmExecutors.direct(), fence);
        server.enqueue(loginResponse("A", 1, A_COOKIE));
        server.enqueue(profileResponse("A", 1));
        assertTrue(auth.login("A", "test-only").isSuccess());
        assertEquals(1L, userId());
    }

    @After public void tearDown() throws Exception {
        workers.shutdownNow();
        server.shutdown();
    }

    @Test public void delayedSuccessfulRefreshCannotUndoLogout() throws Exception {
        try (PendingResponse pending = new PendingResponse(profileResponse("A", 1)
            .addHeader("Set-Cookie", "token_pass=late-a; Path=/"))) {
            route(req -> {
                if (WanEndpoints.logout().equals(req.getPath()) && A_COOKIE.equals(req.getHeader("Cookie"))) {
                    return json("{\"errorCode\":0,\"data\":null}").addHeader("Set-Cookie", EXPIRED);
                }
                if (isProfileFor(req, A_COOKIE)) return pending.block(req);
                return unexpected();
            });
            Future<?> old = workers.submit(auth::refreshUserInfo);
            assertEquals(A_COOKIE, pending.received().getHeader("Cookie"));
            assertEquals(auth.logout(), auth.sessionFence().current());
            assertEquals(4, server.getRequestCount()); // login, profile, in-flight refresh, logout
            pending.release.countDown();
            assertCancelled(old);
            assertSame(AuthSessionState.Unauthenticated.INSTANCE, auth.getSessionState().getValue());
            assertNull(prefs.getSessionCookieJar());
        }
    }

    @Test public void delayedNotLoggedInResponseCannotClearNewAccount() throws Exception {
        try (PendingResponse pending = new PendingResponse(json("{\"errorCode\":-1001,\"data\":null}")
            .addHeader("Set-Cookie", EXPIRED))) {
            route(req -> isProfileFor(req, A_COOKIE) ? pending.block(req) : routeAccountB(req));
            Future<?> old = workers.submit(auth::refreshUserInfo);
            assertEquals(A_COOKIE, pending.received().getHeader("Cookie"));
            assertTrue(auth.login("B", "test-only").isSuccess());
            pending.release.countDown();
            assertCancelled(old);
            assertEquals(2L, userId());
            assertEquals(B_COOKIE, prefs.getSessionCookieJar());
        }
    }

    @Test public void detachedLogoutSendsOnlyOldCookieAndIgnoresLateDeletion() throws Exception {
        try (PendingResponse pending = new PendingResponse(json("{\"errorCode\":0,\"data\":null}")
            .addHeader("Set-Cookie", EXPIRED))) {
            route(req -> WanEndpoints.logout().equals(req.getPath()) ? pending.block(req) : routeAccountB(req));
            Future<?> old = workers.submit(auth::logout);
            assertEquals(A_COOKIE, pending.received().getHeader("Cookie"));
            assertSame(AuthSessionState.Unauthenticated.INSTANCE, auth.getSessionState().getValue());
            assertNull(prefs.getSessionCookieJar());
            assertTrue(auth.login("B", "test-only").isSuccess());
            pending.release.countDown();
            old.get(WAIT_SECONDS, TimeUnit.SECONDS);
            assertEquals(2L, userId());
            assertEquals(B_COOKIE, prefs.getSessionCookieJar());
        }
    }

    @Test public void staleQueuedAccountOperationsNeverUseNewCookie() {
        long queuedUnderA = auth.sessionFence().current();
        route(DefaultAuthRepositoryTest::routeAccountB);
        assertTrue(auth.login("B", "test-only").isSuccess());
        int requestsAfterLogin = server.getRequestCount();
        assertThrows(CancellationException.class, () -> auth.sessionFence().inRequest(queuedUnderA, auth::logout));
        assertThrows(CancellationException.class, () -> auth.sessionFence().inRequest(queuedUnderA, auth::refreshUserInfo));
        assertEquals(requestsAfterLogin, server.getRequestCount());
        assertEquals(2L, userId());
        assertEquals(B_COOKIE, prefs.getSessionCookieJar());
    }

    @Test public void sameSessionUnauthorizedRefreshStillInvalidatesProfileAndCookie() {
        server.enqueue(json("{\"errorCode\":-1001,\"data\":null}"));
        assertNull(auth.refreshUserInfo().getData());
        assertSame(AuthSessionState.Unauthenticated.INSTANCE, auth.getSessionState().getValue());
        assertNull(prefs.getSessionCookieJar());
    }

    private long userId() { return ((AuthSessionState.Authenticated) auth.getSessionState().getValue()).user.id; }

    private void route(Function<RecordedRequest, MockResponse> handler) {
        server.setDispatcher(new Dispatcher() {
            @Override public MockResponse dispatch(RecordedRequest request) { return handler.apply(request); }
        });
    }

    private static MockResponse routeAccountB(RecordedRequest req) {
        if (WanEndpoints.login().equals(req.getPath()) && req.getHeader("Cookie") == null) {
            return loginResponse("B", 2, B_COOKIE);
        }
        if (isProfileFor(req, B_COOKIE)) return profileResponse("B", 2);
        return unexpected();
    }

    private static boolean isProfileFor(RecordedRequest req, String cookie) {
        return WanEndpoints.userInfo().equals(req.getPath()) && cookie.equals(req.getHeader("Cookie"));
    }

    private static void assertCancelled(Future<?> old) {
        ExecutionException err = assertThrows(ExecutionException.class, () -> old.get(WAIT_SECONDS, TimeUnit.SECONDS));
        assertTrue(err.getCause() instanceof CancellationException);
    }

    private static MockResponse unexpected() { return new MockResponse().setResponseCode(500); }
    private static MockResponse json(String body) { return new MockResponse().addHeader("Content-Type", "application/json").setBody(body); }
    private static MockResponse loginResponse(String name, int id, String cookie) {
        return json("{\"errorCode\":0,\"data\":{\"id\":" + id + ",\"username\":\"" + name + "\"}}")
            .addHeader("Set-Cookie", cookie + "; Path=/");
    }
    private static MockResponse profileResponse(String name, int id) {
        return json("{\"errorCode\":0,\"data\":{\"userInfo\":{\"id\":" + id + ",\"username\":\"" + name + "\"}}}");
    }

    private static final class PendingResponse implements AutoCloseable {
        private final BlockingQueue<RecordedRequest> incoming = new ArrayBlockingQueue<>(1);
        private final CountDownLatch release = new CountDownLatch(1);
        private final MockResponse response;

        PendingResponse(MockResponse response) { this.response = response; }
        MockResponse block(RecordedRequest req) {
            incoming.add(req);
            try {
                return release.await(2L * WAIT_SECONDS, TimeUnit.SECONDS) ? response : unexpected();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return unexpected();
            }
        }
        RecordedRequest received() throws InterruptedException {
            RecordedRequest req = incoming.poll(WAIT_SECONDS, TimeUnit.SECONDS);
            assertNotNull("Expected an in-flight HTTP request", req);
            return req;
        }
        @Override public void close() { release.countDown(); }
    }

    private static final class InMemoryPrefs implements PlayHmPreferencesDataSource {
        private final MutableStateHolder<UserSettings> settings = new MutableStateHolder<>(new UserSettings());
        private final MutableStateHolder<String> cookie = new MutableStateHolder<>(null);
        @Override public StateHolder<UserSettings> getUserSettings() { return settings; }
        @Override public StateHolder<String> getSessionCookieJarStream() { return cookie; }
        @Override public String getSessionCookieJar() { return cookie.getValue(); }
        @Override public void setSessionCookieJar(String jar) { cookie.setValue(jar); }
        @Override public void clearSessionCookieJar() { cookie.setValue(null); }
        @Override public void setThemeMode(ThemeMode m) { }
        @Override public void setLanguageMode(LanguageMode m) { }
        @Override public void setSkin(AppSkin m) { }
        @Override public void setReaderFontRatio(ReaderFontRatio m) { }
        @Override public void setQuoteColorScheme(QuoteColorScheme m) { }
        @Override public void setLabToolOrder(List<String> items) { }
    }
}

package com.playhm.android.core.network.interceptor;

import androidx.annotation.NonNull;
import com.playhm.android.core.datastore.PlayHmPreferencesDataSource;
import com.playhm.android.core.network.cookie.WanCookieMerger;
import com.playhm.android.core.network.policy.UpstreamPathPolicy;
import com.playhm.android.core.network.policy.UpstreamPolicy;
import java.io.IOException;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

@Singleton
public final class WanSessionCookieInterceptor implements Interceptor {
    private final PlayHmPreferencesDataSource preferencesDataSource;
    private final Object cookieLock = new Object();

    @Inject
    public WanSessionCookieInterceptor(@NonNull PlayHmPreferencesDataSource preferencesDataSource) {
        this.preferencesDataSource = preferencesDataSource;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request original = chain.request();
        UpstreamPathPolicy policy = UpstreamPolicy.classifyUpstreamPath(original.url().encodedPath());
        Request outbound = original;
        if (policy.session) {
            String jar = preferencesDataSource.getSessionCookieJar();
            if (jar != null && !jar.isBlank()) {
                outbound = original.newBuilder().header("Cookie", jar).build();
            }
        }
        Response response = chain.proceed(outbound);
        List<String> setCookies = response.headers("Set-Cookie");
        if (!setCookies.isEmpty() && policy.session) {
            synchronized (cookieLock) {
                String current = preferencesDataSource.getSessionCookieJar();
                WanCookieMerger.SessionUpdate update = WanCookieMerger.resolveSessionUpdate(current, setCookies);
                if (update instanceof WanCookieMerger.SessionUpdate.Clear) {
                    preferencesDataSource.clearSessionCookieJar();
                } else if (update instanceof WanCookieMerger.SessionUpdate.Write w) {
                    preferencesDataSource.setSessionCookieJar(w.cookieJar);
                }
            }
        }
        return response;
    }
}

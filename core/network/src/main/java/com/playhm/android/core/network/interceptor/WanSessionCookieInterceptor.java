package com.playhm.android.core.network.interceptor;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.session.SessionFence;
import com.playhm.android.core.datastore.PlayHmPreferencesDataSource;
import com.playhm.android.core.network.cookie.WanCookieMerger;
import com.playhm.android.core.network.policy.UpstreamPathPolicy;
import com.playhm.android.core.network.policy.UpstreamPolicy;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.CancellationException;
import javax.inject.Inject;
import javax.inject.Singleton;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

@Singleton
public final class WanSessionCookieInterceptor implements Interceptor {
    private final PlayHmPreferencesDataSource preferencesDataSource;
    private final SessionFence sessions;

    @Inject
    public WanSessionCookieInterceptor(@NonNull PlayHmPreferencesDataSource preferencesDataSource,
                                       @NonNull SessionFence sessions) {
        this.preferencesDataSource = preferencesDataSource;
        this.sessions = sessions;
    }

    /** An explicit old-cookie logout must never merge response cookies into the local session. */
    public static final class DetachedLogout { }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request original = chain.request();
        UpstreamPathPolicy policy = UpstreamPolicy.classifyUpstreamPath(original.url().encodedPath());
        if (!policy.session || original.tag(DetachedLogout.class) != null) return chain.proceed(original);

        long generation = sessions.requestGeneration();
        Request.Builder outbound = original.newBuilder().removeHeader("Cookie");
        if (!sessions.commit(generation, () -> {
            String jar = preferencesDataSource.getSessionCookieJar();
            if (jar != null && !jar.isBlank()) outbound.header("Cookie", jar);
        })) throw new CancellationException("Session changed before sending request");

        Response response = chain.proceed(outbound.build());
        try {
            List<String> setCookies = response.headers("Set-Cookie");
            if (!sessions.commit(generation, () -> {
                if (setCookies.isEmpty()) return;
                String current = preferencesDataSource.getSessionCookieJar();
                WanCookieMerger.SessionUpdate update = WanCookieMerger.resolveSessionUpdate(current, setCookies);
                if (update instanceof WanCookieMerger.SessionUpdate.Clear) {
                    preferencesDataSource.clearSessionCookieJar();
                } else if (update instanceof WanCookieMerger.SessionUpdate.Write w) {
                    preferencesDataSource.setSessionCookieJar(w.cookieJar);
                }
            })) throw new CancellationException("Session changed before receiving response");
            return response;
        } catch (RuntimeException | Error e) {
            response.close();
            throw e;
        }
    }
}

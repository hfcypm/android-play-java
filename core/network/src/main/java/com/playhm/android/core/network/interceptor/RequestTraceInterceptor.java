package com.playhm.android.core.network.interceptor;

import androidx.annotation.NonNull;
import java.io.IOException;
import java.util.UUID;
import javax.inject.Inject;
import javax.inject.Singleton;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;
import timber.log.Timber;

@Singleton
public final class RequestTraceInterceptor implements Interceptor {
    public static final String HEADER_REQUEST_ID = "x-request-id";

    @Inject
    public RequestTraceInterceptor() { }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request original = chain.request();
        String requestId = original.header(HEADER_REQUEST_ID);
        if (requestId == null) requestId = UUID.randomUUID().toString();
        String accept = original.header("Accept");
        if (accept == null) accept = "application/json";
        Request request = original.newBuilder()
            .header(HEADER_REQUEST_ID, requestId)
            .header("Accept", accept)
            .build();
        long startedNs = System.nanoTime();
        try {
            Response response = chain.proceed(request);
            long costMs = (System.nanoTime() - startedNs) / 1_000_000L;
            Timber.tag("wan.http").d(
                "{\"event\":\"wan.fetch\",\"requestId\":\"%s\",\"method\":\"%s\",\"path\":\"%s\",\"status\":%d,\"costMs\":%d}",
                requestId, request.method(), request.url().encodedPath(), response.code(), costMs
            );
            return response;
        } catch (Throwable t) {
            long costMs = (System.nanoTime() - startedNs) / 1_000_000L;
            Timber.tag("wan.http").w(
                "{\"event\":\"wan.fetch.error\",\"requestId\":\"%s\",\"method\":\"%s\",\"path\":\"%s\",\"error\":\"%s\",\"costMs\":%d}",
                requestId, request.method(), request.url().encodedPath(), t.getClass().getSimpleName(), costMs
            );
            throw t;
        }
    }
}

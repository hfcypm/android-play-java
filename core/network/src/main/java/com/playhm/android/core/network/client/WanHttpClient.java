package com.playhm.android.core.network.client;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.playhm.android.core.common.clock.Clock;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.error.WanErrorKind;
import com.playhm.android.core.network.dto.WanDtos;
import com.playhm.android.core.network.interceptor.WanSessionCookieInterceptor.DetachedLogout;
import com.playhm.android.core.network.policy.UpstreamPathPolicy;
import com.playhm.android.core.network.policy.UpstreamPolicy;
import com.playhm.android.core.network.policy.WanEndpoints;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import okhttp3.FormBody;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.Buffer;
import okio.BufferedSource;

public final class WanHttpClient {
    public static final long READ_TIMEOUT_MS = 15_000L;
    public static final long CONNECT_TIMEOUT_MS = 10_000L;
    public static final long TOTAL_TIMEOUT_MS = 20_000L;
    public static final int MAX_RETRIES = 2;
    public static final long BASE_DELAY_MS = 500L;
    public static final long JITTER_MS = 250L;
    public static final long MAX_UPSTREAM_BYTES = 5L * 1024L * 1024L;
    private static final long STREAM_CHUNK_SIZE = 8_192L;
    private static final MediaType JSON_MEDIA_TYPE = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient okHttpClient;
    public final Gson gson;
    private final String baseUrl;
    private final Clock clock;
    private final long maxUpstreamBytes;
    private final long totalTimeoutMs;
    private final int maxGetRetries;
    private final long baseRetryDelayMs;
    private final long jitterMaxMs;

    public WanHttpClient(@NonNull OkHttpClient okHttpClient, @NonNull Gson gson, @NonNull Clock clock) {
        this(okHttpClient, gson, WanEndpoints.BASE_URL, clock,
            MAX_UPSTREAM_BYTES, TOTAL_TIMEOUT_MS, MAX_RETRIES, BASE_DELAY_MS, JITTER_MS);
    }

    public WanHttpClient(
        @NonNull OkHttpClient okHttpClient,
        @NonNull Gson gson,
        @NonNull String baseUrl,
        @NonNull Clock clock,
        long maxUpstreamBytes,
        long totalTimeoutMs,
        int maxGetRetries,
        long baseRetryDelayMs,
        long jitterMaxMs
    ) {
        this.okHttpClient = okHttpClient;
        this.gson = gson;
        this.baseUrl = baseUrl;
        this.clock = clock;
        this.maxUpstreamBytes = maxUpstreamBytes;
        this.totalTimeoutMs = totalTimeoutMs;
        this.maxGetRetries = maxGetRetries;
        this.baseRetryDelayMs = baseRetryDelayMs;
        this.jitterMaxMs = jitterMaxMs;
    }

    /** Best-effort server logout using the previous session's cookie, without modifying the local jar. */
    public void logoutPreviousSession(@NonNull String cookie) throws IOException, WanError {
        Request req = new Request.Builder().url(buildFullUrl(baseUrl, WanEndpoints.logout()))
            .header("Cookie", cookie)
            .tag(DetachedLogout.class, new DetachedLogout())
            .get().build();
        try (Response ignored = okHttpClient.newCall(req).execute()) {
            // Local logout has already happened; this response is not authoritative.
        }
    }

    @NonNull
    public RawHttpResult fetchRaw(@NonNull String path) throws WanError {
        return fetchRaw(path, "GET", null, null, null, true, null, null, Collections.emptyMap(), null);
    }

    @NonNull
    public RawHttpResult fetchRaw(
        @NonNull String path,
        @NonNull String method,
        @Nullable Map<String, String> form,
        @Nullable String jsonBody,
        @Nullable String customBaseUrl,
        boolean enforceUpstreamAllowlist,
        @Nullable Integer retriesOverride,
        @Nullable Long timeoutMsOverride,
        @NonNull Map<String, String> headers,
        @Nullable Charset charset
    ) throws WanError {
        if (enforceUpstreamAllowlist) {
            UpstreamPathPolicy policy = UpstreamPolicy.classifyUpstreamPath(path);
            if (!policy.allowed) {
                int q = path.indexOf('?');
                String pathOnly = q >= 0 ? path.substring(0, q) : path;
                throw new WanError(WanErrorKind.CLIENT, 403, "Blocked upstream path: " + pathOnly);
            }
        }

        String resolvedUrl = buildFullUrl(customBaseUrl != null ? customBaseUrl : baseUrl, path);
        String upperMethod = method.toUpperCase(Locale.ROOT);
        boolean isGet = "GET".equals(upperMethod);
        int maxRetries = isGet ? (retriesOverride != null ? retriesOverride : maxGetRetries) : 0;
        long startedAt = clock.nowMillis();
        long deadline = startedAt + (timeoutMsOverride != null ? timeoutMsOverride : totalTimeoutMs);
        WanError lastError = null;

        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            if (Thread.currentThread().isInterrupted()) {
                throw new CancellationException("HTTP request cancelled");
            }
            if (attempt > 0) {
                long remainingBeforeSleep = deadline - clock.nowMillis();
                if (remainingBeforeSleep <= 0L) {
                    throw lastError != null ? lastError : WanError.timeout("请求超时（总预算耗尽）");
                }
                long expDelay = (long) (baseRetryDelayMs * Math.pow(2.0, attempt - 1));
                long jitter = jitterMaxMs > 0L ? ThreadLocalRandom.current().nextLong(0L, jitterMaxMs + 1L) : 0L;
                long sleepMs = Math.min(expDelay + jitter, remainingBeforeSleep);
                if (sleepMs > 0L) {
                    try {
                        Thread.sleep(sleepMs);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new CancellationException("HTTP retry interrupted");
                    }
                }
            }

            long remaining = deadline - clock.nowMillis();
            if (remaining <= 0L) {
                throw lastError != null ? lastError : WanError.timeout("请求超时（总预算耗尽）");
            }

            try {
                Request request = buildRequest(resolvedUrl, upperMethod, form, jsonBody, headers);
                OkHttpClient callClient = remaining < READ_TIMEOUT_MS
                    ? okHttpClient.newBuilder().callTimeout(remaining, TimeUnit.MILLISECONDS).build()
                    : okHttpClient;
                try (Response resp = callClient.newCall(request).execute()) {
                    String bodyText = readBodyWithCap(resp, maxUpstreamBytes, charset);
                    String ct = resp.header("Content-Type");
                    return new RawHttpResult(
                        resp.code(),
                        resp.isSuccessful(),
                        ct != null ? ct : "",
                        bodyText,
                        attempt + 1,
                        Math.max(0L, clock.nowMillis() - startedAt)
                    );
                }
            } catch (CancellationException ce) {
                throw ce;
            } catch (Throwable t) {
                WanError wanError = WanError.fromThrowable(t);
                lastError = wanError;
                boolean canRetry = isGet && wanError.isRetryable() && attempt < maxRetries;
                if (!canRetry) throw wanError;
            }
        }
        throw lastError != null ? lastError : WanError.network("请求失败");
    }

    public <T> T requestData(@NonNull Type type, @NonNull String path) throws WanError {
        return requestData(type, path, "GET", null);
    }

    public <T> T requestData(
        @NonNull Type type,
        @NonNull String path,
        @NonNull String method,
        @Nullable Map<String, String> form
    ) throws WanError {
        WanDtos.WanEnvelopeDto envelope = requestEnvelope(path, method, form, Collections.emptySet());
        int q = path.indexOf('?');
        String hint = q >= 0 ? path.substring(0, q) : path;
        return decodeElement(type, envelope.data, hint);
    }

    @NonNull
    public WanDtos.WanEnvelopeDto requestEnvelope(
        @NonNull String path,
        @NonNull String method,
        @Nullable Map<String, String> form,
        @NonNull Set<Integer> acceptBusinessCodes
    ) throws WanError {
        RawHttpResult raw = fetchRaw(path, method, form, null, null, true, null, null, Collections.emptyMap(), null);
        if (!raw.ok) {
            throw WanError.fromStatus(raw.status);
        }
        WanDtos.WanEnvelopeDto envelope;
        try {
            envelope = gson.fromJson(raw.text, WanDtos.WanEnvelopeDto.class);
        } catch (Exception e) {
            String snippet = raw.text.length() > 120 ? raw.text.substring(0, 120) : raw.text;
            throw WanError.parse("JSON 解析失败: " + snippet, e);
        }
        if (envelope == null) {
            throw WanError.parse("JSON 解析失败: empty body");
        }
        if (envelope.errorCode != WanError.WAN_ERROR_SUCCESS && !acceptBusinessCodes.contains(envelope.errorCode)) {
            throw WanError.business(envelope.errorCode, envelope.errorMsg);
        }
        return envelope;
    }

    public <T> T decodeElement(@NonNull Type type, @Nullable JsonElement element, @NonNull String pathHint) throws WanError {
        if (element == null || element.isJsonNull()) {
            throw WanError.parse("响应缺少 data 字段: " + pathHint);
        }
        try {
            T result = gson.fromJson(element, type);
            if (result == null) throw WanError.parse("响应结构不符: " + pathHint);
            return result;
        } catch (WanError we) {
            throw we;
        } catch (Exception e) {
            throw WanError.parse("响应结构不符: " + pathHint + " " + e.getMessage(), e);
        }
    }

    private String buildFullUrl(String root, String path) throws WanError {
        String normalizedRoot = root.endsWith("/") ? root.substring(0, root.length() - 1) : root;
        String normalizedPath = path.startsWith("/") ? path : "/" + path;
        String full = normalizedRoot + normalizedPath;
        if (HttpUrl.parse(full) == null) {
            throw new WanError(WanErrorKind.CLIENT, 400, "非法请求地址: " + path);
        }
        return full;
    }

    private Request buildRequest(String url, String method, @Nullable Map<String, String> form,
                                 @Nullable String jsonBody, @NonNull Map<String, String> headers) {
        Request.Builder builder = new Request.Builder().url(url);
        for (Map.Entry<String, String> e : headers.entrySet()) {
            builder.header(e.getKey(), e.getValue());
        }
        if ("GET".equals(method)) {
            builder.get();
        } else if (form != null) {
            FormBody.Builder fb = new FormBody.Builder();
            for (Map.Entry<String, String> e : form.entrySet()) fb.add(e.getKey(), e.getValue());
            builder.method(method, fb.build());
        } else if (jsonBody != null) {
            builder.method(method, RequestBody.create(jsonBody, JSON_MEDIA_TYPE));
        } else {
            builder.method(method, RequestBody.create(new byte[0], null));
        }
        return builder.build();
    }

    private String readBodyWithCap(Response response, long maxBytes, @Nullable Charset overrideCharset) throws Exception {
        ResponseBody body = response.body();
        if (body == null) return "";
        if (body.contentLength() > maxBytes) {
            throw new WanError(WanErrorKind.SERVER, -1, "上游响应过大（>" + maxBytes + " 字节）");
        }
        BufferedSource source = body.source();
        Buffer buffer = new Buffer();
        long totalRead = 0L;
        while (true) {
            long read = source.read(buffer, STREAM_CHUNK_SIZE);
            if (read == -1L) break;
            totalRead += read;
            if (totalRead > maxBytes) {
                buffer.clear();
                throw new WanError(WanErrorKind.SERVER, -1, "上游响应过大（>" + maxBytes + " 字节）");
            }
        }
        Charset cs = overrideCharset;
        if (cs == null && body.contentType() != null) {
            cs = body.contentType().charset(StandardCharsets.UTF_8);
        }
        if (cs == null) cs = StandardCharsets.UTF_8;
        return buffer.readString(cs);
    }
}

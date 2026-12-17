package com.playhm.android.core.common.error;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.SocketTimeoutException;

public class WanError extends Exception {
    public static final int WAN_ERROR_SUCCESS = 0;
    public static final int WAN_ERROR_NOT_LOGIN = -1001;

    @NonNull public final WanErrorKind kind;
    public final int code;
    @NonNull private final String errorMessage;

    public WanError(@NonNull WanErrorKind kind, @NonNull String message) {
        this(kind, -1, message, null);
    }

    public WanError(@NonNull WanErrorKind kind, int code, @NonNull String message) {
        this(kind, code, message, null);
    }

    public WanError(
        @NonNull WanErrorKind kind,
        int code,
        @NonNull String message,
        @Nullable Throwable cause
    ) {
        super(message, cause);
        this.kind = kind;
        this.code = code;
        this.errorMessage = message;
    }

    @NonNull
    @Override
    public String getMessage() {
        return errorMessage;
    }

    public boolean isRetryable() {
        return kind == WanErrorKind.NETWORK || kind == WanErrorKind.TIMEOUT;
    }

    public boolean isNotLoggedIn() {
        return kind == WanErrorKind.BUSINESS && code == WAN_ERROR_NOT_LOGIN;
    }

    @NonNull
    @Override
    public String toString() {
        if (kind == WanErrorKind.BUSINESS) {
            return errorMessage;
        }
        return kind.wireName + "(" + code + "): " + errorMessage;
    }

    @NonNull
    public static WanError fromStatus(int status) {
        WanErrorKind kind = status >= 500 ? WanErrorKind.SERVER : WanErrorKind.CLIENT;
        return new WanError(kind, status, "HTTP " + status);
    }

    @NonNull public static WanError parse(@NonNull String message) { return parse(message, null); }
    @NonNull public static WanError parse(@NonNull String message, @Nullable Throwable cause) {
        return new WanError(WanErrorKind.PARSE, -1, message, cause);
    }

    @NonNull public static WanError business(int code, @NonNull String message) {
        return new WanError(WanErrorKind.BUSINESS, code, message);
    }

    @NonNull public static WanError timeout() { return timeout("请求超时", null); }
    @NonNull public static WanError timeout(@NonNull String message) { return timeout(message, null); }
    @NonNull public static WanError timeout(@NonNull String message, @Nullable Throwable cause) {
        return new WanError(WanErrorKind.TIMEOUT, -1, message, cause);
    }

    @NonNull public static WanError network(@NonNull String message) { return network(message, null); }
    @NonNull public static WanError network(@NonNull String message, @Nullable Throwable cause) {
        return new WanError(WanErrorKind.NETWORK, -1, message, cause);
    }

    @NonNull
    public static WanError fromThrowable(@NonNull Throwable throwable) {
        if (throwable instanceof WanError we) return we;
        if (throwable instanceof SocketTimeoutException || throwable instanceof InterruptedIOException) {
            String msg = throwable.getMessage();
            return timeout(msg != null ? msg : "请求超时", throwable);
        }
        if (throwable instanceof IOException) {
            String msg = throwable.getMessage();
            return network(msg != null ? msg : "网络连接失败", throwable);
        }
        String msg = throwable.getMessage();
        return network(msg != null ? msg : throwable.toString(), throwable);
    }

    public static boolean isNotLoggedInError(@Nullable Throwable throwable) {
        return throwable instanceof WanError we && we.isNotLoggedIn();
    }
}

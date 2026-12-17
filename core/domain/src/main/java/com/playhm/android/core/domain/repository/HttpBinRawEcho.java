package com.playhm.android.core.domain.repository;

import androidx.annotation.NonNull;
import java.util.Objects;

public final class HttpBinRawEcho {
    public final int status;
    public final long costMs;
    @NonNull public final String body;

    public HttpBinRawEcho(
        int status,
        long costMs,
        @NonNull String body
    ) {
        this.status = status;
        this.costMs = costMs;
        this.body = body;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof HttpBinRawEcho that)) return false;
        return status == that.status && costMs == that.costMs && Objects.equals(body, that.body);
    }

    @Override
    public int hashCode() {
        return Objects.hash(status, costMs, body);
    }

    @NonNull
    @Override
    public String toString() {
        return "HttpBinRawEcho(" + "status=" + status + ", " + "costMs=" + costMs + ", " + "body=" + body + ")";
    }
}

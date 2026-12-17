package com.playhm.android.core.network.client;

import androidx.annotation.NonNull;
import java.util.Objects;

public final class RawHttpResult {
    public final int status;
    public final boolean ok;
    @NonNull public final String contentType;
    @NonNull public final String text;
    public final int attempts;
    public final long costMs;

    public RawHttpResult(int status, boolean ok, @NonNull String contentType,
                         @NonNull String text, int attempts, long costMs) {
        this.status = status;
        this.ok = ok;
        this.contentType = contentType;
        this.text = text;
        this.attempts = attempts;
        this.costMs = costMs;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RawHttpResult that)) return false;
        return status == that.status && ok == that.ok && attempts == that.attempts
            && costMs == that.costMs && Objects.equals(contentType, that.contentType)
            && Objects.equals(text, that.text);
    }

    @Override public int hashCode() { return Objects.hash(status, ok, contentType, text, attempts, costMs); }
}

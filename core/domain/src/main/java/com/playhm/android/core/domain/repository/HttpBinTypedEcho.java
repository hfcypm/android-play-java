package com.playhm.android.core.domain.repository;

import androidx.annotation.NonNull;
import java.util.Objects;

public final class HttpBinTypedEcho {
    @NonNull public final String url;
    @NonNull public final String origin;

    public HttpBinTypedEcho(
        @NonNull String url,
        @NonNull String origin
    ) {
        this.url = url;
        this.origin = origin;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof HttpBinTypedEcho that)) return false;
        return Objects.equals(url, that.url) && Objects.equals(origin, that.origin);
    }

    @Override
    public int hashCode() {
        return Objects.hash(url, origin);
    }

    @NonNull
    @Override
    public String toString() {
        return "HttpBinTypedEcho(" + "url=" + url + ", " + "origin=" + origin + ")";
    }
}

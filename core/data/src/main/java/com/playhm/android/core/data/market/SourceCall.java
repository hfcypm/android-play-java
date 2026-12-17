package com.playhm.android.core.data.market;

import androidx.annotation.NonNull;
import java.util.function.Function;

public final class SourceCall<T> {
    public final T value;
    @NonNull public final MarketSourceName source;
    public final long costMs;

    public SourceCall(T value, @NonNull MarketSourceName source, long costMs) {
        this.value = value;
        this.source = source;
        this.costMs = costMs;
    }

    @NonNull public <R> SourceCall<R> map(@NonNull Function<T, R> block) {
        return new SourceCall<>(block.apply(value), source, costMs);
    }
}

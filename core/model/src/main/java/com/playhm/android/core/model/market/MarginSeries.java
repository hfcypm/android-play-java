package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.List;
import java.util.Objects;

public final class MarginSeries {
    @NonNull public final String code;
    @NonNull public final List<MarginDay> days;

    public MarginSeries(
        @NonNull String code,
        @NonNull List<MarginDay> days
    ) {
        this.code = code;
        this.days = days;
    }

    @Nullable public MarginDay getLatest() { return days.isEmpty() ? null : days.get(0); }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MarginSeries that)) return false;
        return Objects.equals(code, that.code) && Objects.equals(days, that.days);
    }

    @Override
    public int hashCode() {
        return Objects.hash(code, days);
    }

    @NonNull
    @Override
    public String toString() {
        return "MarginSeries(" + "code=" + code + ", " + "days=" + days + ")";
    }
}

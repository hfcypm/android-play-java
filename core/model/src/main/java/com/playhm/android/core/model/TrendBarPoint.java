package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import java.util.Objects;

public final class TrendBarPoint {
    @NonNull public final String key;
    @NonNull public final String label;
    public final int value;

    public TrendBarPoint(
        @NonNull String key,
        @NonNull String label,
        int value
    ) {
        this.key = key;
        this.label = label;
        this.value = value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TrendBarPoint that)) return false;
        return Objects.equals(key, that.key) && Objects.equals(label, that.label) && value == that.value;
    }

    @Override
    public int hashCode() {
        return Objects.hash(key, label, value);
    }

    @NonNull
    @Override
    public String toString() {
        return "TrendBarPoint(" + "key=" + key + ", " + "label=" + label + ", " + "value=" + value + ")";
    }
}

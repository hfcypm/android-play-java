package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public enum QuoteColorScheme {
    RED_UP("red_up"), GREEN_UP("green_up");
    public static final QuoteColorScheme DEFAULT = RED_UP;
    @NonNull public final String storageValue;
    QuoteColorScheme(@NonNull String storageValue) { this.storageValue = storageValue; }
    @NonNull public static QuoteColorScheme fromStorage(@Nullable String value) {
        if (value == null) return DEFAULT;
        for (QuoteColorScheme s : values()) if (s.storageValue.equals(value)) return s;
        return DEFAULT;
    }
}

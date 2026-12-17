package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public enum ThemeMode {
    SYSTEM("system"), LIGHT("light"), DARK("dark");
    @NonNull public final String storageValue;
    ThemeMode(@NonNull String storageValue) { this.storageValue = storageValue; }
    @NonNull public static ThemeMode fromStorage(@Nullable String value) {
        if (value == null) return SYSTEM;
        for (ThemeMode m : values()) if (m.storageValue.equals(value)) return m;
        return SYSTEM;
    }
}

package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public enum LanguageMode {
    SYSTEM("system", ""), ZH("zh", "zh-CN"), EN("en", "en-US");
    @NonNull public final String storageValue;
    @NonNull public final String languageTag;
    LanguageMode(@NonNull String storageValue, @NonNull String languageTag) {
        this.storageValue = storageValue;
        this.languageTag = languageTag;
    }
    @NonNull public static LanguageMode fromStorage(@Nullable String value) {
        if (value == null) return SYSTEM;
        for (LanguageMode m : values()) if (m.storageValue.equals(value)) return m;
        return SYSTEM;
    }
}

package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public enum AppSkin {
    NONE("none", "none", "noneDesc"),
    SPRING_FESTIVAL("spring-festival", "springFestival", "springFestivalDesc"),
    CHRISTMAS("christmas", "christmas", "christmasDesc"),
    HALLOWEEN("halloween", "halloween", "halloweenDesc"),
    MID_AUTUMN("mid-autumn", "midAutumn", "midAutumnDesc"),
    QIXI("qixi", "qixi", "qixiDesc"),
    DUANWU("duanwu", "duanwu", "duanwuDesc");

    public static final AppSkin DEFAULT = NONE;
    @NonNull public final String id;
    @NonNull public final String labelKey;
    @NonNull public final String descKey;
    AppSkin(@NonNull String id, @NonNull String labelKey, @NonNull String descKey) {
        this.id = id; this.labelKey = labelKey; this.descKey = descKey;
    }
    @NonNull public static AppSkin resolve(@Nullable String value) {
        if (value == null) return DEFAULT;
        for (AppSkin s : values()) if (s.id.equals(value)) return s;
        return DEFAULT;
    }
}

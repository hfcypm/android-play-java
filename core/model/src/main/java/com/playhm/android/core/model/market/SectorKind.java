package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;

public enum SectorKind {
    INDUSTRY("m:90 t:2 f:!50", "行业"), CONCEPT("m:90 t:3 f:!50", "概念"), REGION("m:90 t:1", "地域");
    @NonNull public final String fs;
    @NonNull public final String titleZh;
    SectorKind(@NonNull String fs, @NonNull String titleZh) { this.fs = fs; this.titleZh = titleZh; }
}

package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.List;

public enum BoardSegment {
    SH("sh", "沪市", "m:1 t:2,m:1 t:23", List.of("6"), 2270),
    SZ("sz", "深市", "m:0 t:6,m:0 t:80", List.of("0", "3"), 2880),
    BJ("bj", "京市", "m:0 t:81 s:2048", List.of("8", "9", "4"), 270);
    @NonNull public final String key;
    @NonNull public final String titleZh;
    @NonNull public final String fs;
    @NonNull public final List<String> codePrefixes;
    public final int approxCount;
    BoardSegment(@NonNull String key, @NonNull String titleZh, @NonNull String fs,
                 @NonNull List<String> codePrefixes, int approxCount) {
        this.key = key; this.titleZh = titleZh; this.fs = fs;
        this.codePrefixes = codePrefixes; this.approxCount = approxCount;
    }
    @NonNull public static BoardSegment fromKey(@Nullable String key) {
        if (key == null) return SH;
        for (BoardSegment s : values()) if (s.key.equals(key)) return s;
        return SH;
    }
}

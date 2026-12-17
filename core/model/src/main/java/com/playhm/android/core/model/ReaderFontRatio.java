package com.playhm.android.core.model;

import androidx.annotation.NonNull;

public enum ReaderFontRatio {
    SMALL(90), MEDIUM(100), LARGE(120);
    public final int ratio;
    ReaderFontRatio(int ratio) { this.ratio = ratio; }
    @NonNull public static ReaderFontRatio fromRatio(int value) {
        for (ReaderFontRatio r : values()) if (r.ratio == value) return r;
        return MEDIUM;
    }
}

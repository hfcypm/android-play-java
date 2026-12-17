package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;

public enum Adjust {
    NONE(0, "不复权"), PRE(1, "前复权"), POST(2, "后复权");
    public final int fqt;
    @NonNull public final String titleZh;
    Adjust(int fqt, @NonNull String titleZh) { this.fqt = fqt; this.titleZh = titleZh; }
}

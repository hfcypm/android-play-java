package com.playhm.android.core.data.market;

import androidx.annotation.NonNull;

public enum MarketSourceName {
    EASTMONEY("东方财富"),
    TENCENT("腾讯"),
    LOCAL("本地计算"),
    CACHE("缓存");

    @NonNull public final String label;
    MarketSourceName(@NonNull String label) { this.label = label; }
}

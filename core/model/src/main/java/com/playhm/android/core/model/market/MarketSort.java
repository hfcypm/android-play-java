package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.async.Pair;

public enum MarketSort {
    CHANGE("f3", "涨幅榜"), AMOUNT("f6", "成交额"), TURNOVER("f8", "换手率"),
    FUND_FLOW("f62", "主力净流入"), AMPLITUDE("f7", "振幅");
    @NonNull public final String fid;
    @NonNull public final String titleZh;
    MarketSort(@NonNull String fid, @NonNull String titleZh) { this.fid = fid; this.titleZh = titleZh; }
    @NonNull public Pair<String, String> withOrder(boolean desc) { return Pair.of(fid, desc ? "1" : "0"); }
}

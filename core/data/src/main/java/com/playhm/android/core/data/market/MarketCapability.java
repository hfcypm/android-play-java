package com.playhm.android.core.data.market;

import androidx.annotation.NonNull;

public enum MarketCapability {
    QUOTE_LIST("个股列表", true),
    QUOTE_SNAPSHOT("个股快照", true),
    INDEX_SNAPSHOT("指数快照", true),
    MINUTE("分时", true),
    KLINE("K线", false),
    ORDER_BOOK("五档盘口", false),
    TICKS("逐笔成交", true),
    FUND_FLOW("资金流", false),
    LIMIT_POOL("涨停池", false),
    BREADTH("涨跌分布", true),
    SECTOR_LIST("板块列表", true),
    SECTOR_DETAIL("板块详情", false),
    MARGIN("两融", false),
    BILLBOARD("龙虎榜/大宗", false),
    KLINE_TENCENT("腾讯K线", false);

    @NonNull public final String label;
    public final boolean hasFallback;

    MarketCapability(@NonNull String label, boolean hasFallback) {
        this.label = label;
        this.hasFallback = hasFallback;
    }
}

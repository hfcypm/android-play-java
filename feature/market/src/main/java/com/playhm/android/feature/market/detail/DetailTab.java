package com.playhm.android.feature.market.detail;

import androidx.annotation.StringRes;
import com.playhm.android.core.designsystem.R;

public enum DetailTab {
    CHART(R.string.market_detail_tab_chart),
    ORDER_BOOK(R.string.market_detail_tab_order_book),
    TICKS(R.string.market_detail_tab_ticks),
    FUND_FLOW(R.string.market_detail_tab_fund_flow),
    DEPTH(R.string.market_detail_tab_depth),
    MARGIN(R.string.market_detail_tab_margin);
    @StringRes public final int titleRes;
    DetailTab(@StringRes int titleRes) { this.titleRes = titleRes; }
}

package com.playhm.android.feature.market;

import android.content.Context;
import androidx.annotation.NonNull;
import com.playhm.android.core.designsystem.R;
import com.playhm.android.core.model.market.*;

public final class MarketStrings {
    private MarketStrings() { }
    @NonNull public static String label(@NonNull Context c, @NonNull MarketModule m) {
        return c.getString(switch (m) {
            case CSI_ALL -> R.string.market_module_csi_all;
            case BOARD -> R.string.market_module_board;
            case CHINEXT -> R.string.market_module_chinext;
            case STAR -> R.string.market_module_star;
            case BSE -> R.string.market_module_bse;
        });
    }
    @NonNull public static String description(@NonNull Context c, @NonNull MarketModule m) {
        return c.getString(switch (m) {
            case CSI_ALL -> R.string.market_module_csi_all_desc;
            case BOARD -> R.string.market_module_board_desc;
            case CHINEXT -> R.string.market_module_chinext_desc;
            case STAR -> R.string.market_module_star_desc;
            case BSE -> R.string.market_module_bse_desc;
        });
    }
    @NonNull public static String label(@NonNull Context c, @NonNull BoardSegment s) {
        return c.getString(switch (s) { case SH -> R.string.market_segment_sh; case SZ -> R.string.market_segment_sz; case BJ -> R.string.market_segment_bj; });
    }
    @NonNull public static String label(@NonNull Context c, @NonNull SectorKind k) {
        return c.getString(switch (k) { case INDUSTRY -> R.string.market_sector_industry; case CONCEPT -> R.string.market_sector_concept; case REGION -> R.string.market_sector_region; });
    }
    @NonNull public static String label(@NonNull Context c, @NonNull MarketSort s) {
        return c.getString(switch (s) {
            case CHANGE -> R.string.market_sort_change; case AMOUNT -> R.string.market_sort_amount;
            case TURNOVER -> R.string.market_sort_turnover; case FUND_FLOW -> R.string.market_sort_fund_flow; case AMPLITUDE -> R.string.market_sort_amplitude;
        });
    }
    @NonNull public static String label(@NonNull Context c, @NonNull ChartMode m) {
        return c.getString(switch (m) { case MINUTE -> R.string.market_chart_mode_minute; case MINUTE_5D -> R.string.market_chart_mode_minute_5d; case KLINE -> R.string.market_chart_mode_kline; });
    }
    @NonNull public static String label(@NonNull Context c, @NonNull KPeriod p) {
        return c.getString(switch (p) {
            case MIN5 -> R.string.market_period_5m; case MIN15 -> R.string.market_period_15m; case MIN30 -> R.string.market_period_30m;
            case MIN60 -> R.string.market_period_60m; case DAY -> R.string.market_period_day; case WEEK -> R.string.market_period_week; case MONTH -> R.string.market_period_month;
        });
    }
    @NonNull public static String label(@NonNull Context c, @NonNull Adjust a) {
        return c.getString(switch (a) { case NONE -> R.string.market_adjust_none; case PRE -> R.string.market_adjust_pre; case POST -> R.string.market_adjust_post; });
    }
}

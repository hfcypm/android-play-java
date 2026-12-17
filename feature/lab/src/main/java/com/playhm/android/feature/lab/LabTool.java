package com.playhm.android.feature.lab;

import androidx.annotation.NonNull;
import com.playhm.android.core.designsystem.R;

public enum LabTool {
    CALCULATOR(R.string.lab_calc_title, R.string.lab_calc_desc, "±÷"),
    PIXEL_CONVERTER(R.string.lab_pixel_title, R.string.lab_pixel_desc, "VP"),
    PROVINCE_CITY(R.string.lab_province_title, R.string.lab_province_desc, "省市"),
    LUCKY_DRAW(R.string.lab_lucky_title, R.string.lab_lucky_desc, "9x"),
    TODO(R.string.lab_todo_title, R.string.lab_todo_desc, "✓"),
    GOALS(R.string.lab_goals_title, R.string.lab_goals_desc, "%"),
    SWIPER(R.string.lab_swiper_title, R.string.lab_swiper_desc, "⇄"),
    NAV_DEMO(R.string.lab_nav_title, R.string.lab_nav_desc, "⇶"),
    NET_TEST(R.string.lab_net_title, R.string.lab_net_desc, "HTTP");

    public final int titleRes, descRes;
    @NonNull public final String badge;
    LabTool(int titleRes, int descRes, @NonNull String badge) { this.titleRes = titleRes; this.descRes = descRes; this.badge = badge; }
}

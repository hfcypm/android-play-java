package com.playhm.android.feature.market;

import android.content.Context;
import androidx.annotation.NonNull;

public interface MarketEntry {
    void openHub(@NonNull Context context);
    void openModule(@NonNull Context context, @NonNull String moduleKey);
}

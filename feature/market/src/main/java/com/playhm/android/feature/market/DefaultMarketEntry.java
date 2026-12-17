package com.playhm.android.feature.market;

import android.content.Context;
import androidx.annotation.NonNull;
import com.playhm.android.feature.market.board.MarketBoardActivity;
import com.playhm.android.feature.market.hub.MarketHubActivity;

public final class DefaultMarketEntry implements MarketEntry {
    @Override public void openHub(@NonNull Context context) { context.startActivity(MarketHubActivity.createIntent(context)); }
    @Override public void openModule(@NonNull Context context, @NonNull String moduleKey) { context.startActivity(MarketBoardActivity.createIntent(context, moduleKey)); }
}

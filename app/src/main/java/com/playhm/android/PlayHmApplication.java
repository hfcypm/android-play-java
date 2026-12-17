package com.playhm.android;

import android.app.Application;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.domain.repository.SettingsRepository;
import com.playhm.android.core.model.UserSettings;
import com.playhm.android.feature.lab.*;
import com.playhm.android.feature.market.DefaultMarketEntry;
import com.playhm.android.feature.market.search.MarketSearchActivity;
import com.playhm.android.feature.reader.WebDetailActivity;
import com.playhm.android.feature.system.TreeDetailActivity;
import dagger.hilt.android.HiltAndroidApp;
import javax.inject.Inject;
import timber.log.Timber;

@HiltAndroidApp
public class PlayHmApplication extends Application {
    @Inject SettingsRepository settingsRepository;

    @Override public void onCreate() {
        super.onCreate();
        if (BuildConfig.DEBUG) Timber.plant(new Timber.DebugTree());
        try {
            UserSettings saved = settingsRepository.getUserSettings().getValue();
            PlayHmThemeManager.applyThemeMode(saved.themeMode);
            PlayHmThemeManager.applyLanguageMode(saved.languageMode);
        } catch (Throwable ignored) { }
        TreeDetailActivity.articleOpener = (ctx, url, title) -> ctx.startActivity(WebDetailActivity.createIntent(ctx, url, title));
        DefaultMarketEntry entry = new DefaultMarketEntry();
        LabActivity.marketEntryOpener = entry::openHub;
        StockFlashListActivity.stockSearchOpener = ctx -> ctx.startActivity(MarketSearchActivity.createIntent(ctx));
    }
}

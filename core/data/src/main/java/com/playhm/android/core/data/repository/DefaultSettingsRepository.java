package com.playhm.android.core.data.repository;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.async.StateHolder;
import com.playhm.android.core.datastore.PlayHmPreferencesDataSource;
import com.playhm.android.core.domain.repository.SettingsRepository;
import com.playhm.android.core.model.*;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public final class DefaultSettingsRepository implements SettingsRepository {
    private final PlayHmPreferencesDataSource prefs;
    @Inject public DefaultSettingsRepository(@NonNull PlayHmPreferencesDataSource prefs) { this.prefs = prefs; }
    @NonNull @Override public StateHolder<UserSettings> getUserSettings() { return prefs.getUserSettings(); }
    @Override public void setThemeMode(@NonNull ThemeMode mode) { prefs.setThemeMode(mode); }
    @Override public void setLanguageMode(@NonNull LanguageMode mode) { prefs.setLanguageMode(mode); }
    @Override public void setSkin(@NonNull AppSkin skin) { prefs.setSkin(skin); }
    @Override public void setReaderFontRatio(@NonNull ReaderFontRatio ratio) { prefs.setReaderFontRatio(ratio); }
    @Override public void setQuoteColorScheme(@NonNull QuoteColorScheme scheme) { prefs.setQuoteColorScheme(scheme); }
    @Override public void setLabToolOrder(@NonNull List<String> order) { prefs.setLabToolOrder(order); }
}

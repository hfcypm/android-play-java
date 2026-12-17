package com.playhm.android.core.datastore;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.common.async.StateHolder;
import com.playhm.android.core.model.AppSkin;
import com.playhm.android.core.model.LanguageMode;
import com.playhm.android.core.model.QuoteColorScheme;
import com.playhm.android.core.model.ReaderFontRatio;
import com.playhm.android.core.model.ThemeMode;
import com.playhm.android.core.model.UserSettings;
import java.util.List;

public interface PlayHmPreferencesDataSource {
    @NonNull StateHolder<UserSettings> getUserSettings();
    @NonNull StateHolder<String> getSessionCookieJarStream();

    @Nullable String getSessionCookieJar();
    void setSessionCookieJar(@Nullable String cookieJar);
    void clearSessionCookieJar();

    void setThemeMode(@NonNull ThemeMode mode);
    void setLanguageMode(@NonNull LanguageMode mode);
    void setSkin(@NonNull AppSkin skin);
    void setReaderFontRatio(@NonNull ReaderFontRatio ratio);
    void setQuoteColorScheme(@NonNull QuoteColorScheme scheme);
    void setLabToolOrder(@NonNull List<String> order);
}

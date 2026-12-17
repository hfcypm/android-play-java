package com.playhm.android.core.domain.repository;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.async.StateHolder;
import com.playhm.android.core.model.AppSkin;
import com.playhm.android.core.model.LanguageMode;
import com.playhm.android.core.model.QuoteColorScheme;
import com.playhm.android.core.model.ReaderFontRatio;
import com.playhm.android.core.model.ThemeMode;
import com.playhm.android.core.model.UserSettings;
import java.util.List;

public interface SettingsRepository {
    @NonNull StateHolder<UserSettings> getUserSettings();
    void setThemeMode(@NonNull ThemeMode mode);
    void setLanguageMode(@NonNull LanguageMode mode);
    void setSkin(@NonNull AppSkin skin);
    void setReaderFontRatio(@NonNull ReaderFontRatio ratio);
    void setQuoteColorScheme(@NonNull QuoteColorScheme scheme);
    void setLabToolOrder(@NonNull List<String> order);
}

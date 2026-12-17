package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class UserSettings {
    @NonNull public final ThemeMode themeMode;
    @NonNull public final LanguageMode languageMode;
    @NonNull public final AppSkin skin;
    @NonNull public final ReaderFontRatio readerFontRatio;
    @NonNull public final QuoteColorScheme quoteColorScheme;
    @NonNull public final List<String> labToolOrder;

    public UserSettings(
        @NonNull ThemeMode themeMode,
        @NonNull LanguageMode languageMode,
        @NonNull AppSkin skin,
        @NonNull ReaderFontRatio readerFontRatio,
        @NonNull QuoteColorScheme quoteColorScheme,
        @NonNull List<String> labToolOrder
    ) {
        this.themeMode = themeMode;
        this.languageMode = languageMode;
        this.skin = skin;
        this.readerFontRatio = readerFontRatio;
        this.quoteColorScheme = quoteColorScheme;
        this.labToolOrder = labToolOrder;
    }

    public UserSettings() {
        this(ThemeMode.SYSTEM, LanguageMode.SYSTEM, AppSkin.DEFAULT,
            ReaderFontRatio.MEDIUM, QuoteColorScheme.DEFAULT, Collections.emptyList());
    }

    @NonNull public UserSettings withThemeMode(@NonNull ThemeMode v) { return new UserSettings(v, languageMode, skin, readerFontRatio, quoteColorScheme, labToolOrder); }
    @NonNull public UserSettings withLanguageMode(@NonNull LanguageMode v) { return new UserSettings(themeMode, v, skin, readerFontRatio, quoteColorScheme, labToolOrder); }
    @NonNull public UserSettings withSkin(@NonNull AppSkin v) { return new UserSettings(themeMode, languageMode, v, readerFontRatio, quoteColorScheme, labToolOrder); }
    @NonNull public UserSettings withReaderFontRatio(@NonNull ReaderFontRatio v) { return new UserSettings(themeMode, languageMode, skin, v, quoteColorScheme, labToolOrder); }
    @NonNull public UserSettings withQuoteColorScheme(@NonNull QuoteColorScheme v) { return new UserSettings(themeMode, languageMode, skin, readerFontRatio, v, labToolOrder); }
    @NonNull public UserSettings withLabToolOrder(@NonNull List<String> v) { return new UserSettings(themeMode, languageMode, skin, readerFontRatio, quoteColorScheme, v); }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UserSettings that)) return false;
        return Objects.equals(themeMode, that.themeMode) && Objects.equals(languageMode, that.languageMode) && Objects.equals(skin, that.skin) && Objects.equals(readerFontRatio, that.readerFontRatio) && Objects.equals(quoteColorScheme, that.quoteColorScheme) && Objects.equals(labToolOrder, that.labToolOrder);
    }

    @Override
    public int hashCode() {
        return Objects.hash(themeMode, languageMode, skin, readerFontRatio, quoteColorScheme, labToolOrder);
    }

    @NonNull
    @Override
    public String toString() {
        return "UserSettings(" + "themeMode=" + themeMode + ", " + "languageMode=" + languageMode + ", " + "skin=" + skin + ", " + "readerFontRatio=" + readerFontRatio + ", " + "quoteColorScheme=" + quoteColorScheme + ", " + "labToolOrder=" + labToolOrder + ")";
    }
}

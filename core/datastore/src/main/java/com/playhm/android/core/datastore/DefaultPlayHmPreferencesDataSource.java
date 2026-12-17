package com.playhm.android.core.datastore;

import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.common.async.MutableStateHolder;
import com.playhm.android.core.common.async.StateHolder;
import com.playhm.android.core.model.AppSkin;
import com.playhm.android.core.model.LanguageMode;
import com.playhm.android.core.model.QuoteColorScheme;
import com.playhm.android.core.model.ReaderFontRatio;
import com.playhm.android.core.model.ThemeMode;
import com.playhm.android.core.model.UserSettings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public final class DefaultPlayHmPreferencesDataSource implements PlayHmPreferencesDataSource {
    public static final String PREFS_NAME = "playhm_preferences";

    private static final String KEY_THEME_MODE = "app_theme";
    private static final String KEY_LANGUAGE_MODE = "app_language";
    private static final String KEY_SKIN = "app_skin";
    private static final String KEY_READER_FONT_RATIO = "reader_font_ratio";
    private static final String KEY_QUOTE_COLOR_SCHEME = "quote_color_scheme";
    private static final String KEY_LAB_TOOL_ORDER = "lab_tool_order";
    private static final String KEY_WAN_AUTH_COOKIE_JAR = "wan_auth_cookie_jar";

    private final SharedPreferences prefs;
    private final MutableStateHolder<UserSettings> settingsState;
    private final MutableStateHolder<String> cookieState;
    @SuppressWarnings("FieldCanBeLocal")
    private final SharedPreferences.OnSharedPreferenceChangeListener listener;

    @Inject
    public DefaultPlayHmPreferencesDataSource(@NonNull SharedPreferences prefs) {
        this.prefs = prefs;
        this.settingsState = new MutableStateHolder<>(readSettings());
        this.cookieState = new MutableStateHolder<>(readCookie());
        this.listener = (sp, key) -> {
            if (KEY_WAN_AUTH_COOKIE_JAR.equals(key) || key == null) {
                cookieState.setValue(readCookie());
            }
            if (!KEY_WAN_AUTH_COOKIE_JAR.equals(key) || key == null) {
                settingsState.setValue(readSettings());
            }
        };
        this.prefs.registerOnSharedPreferenceChangeListener(this.listener);
    }

    private UserSettings readSettings() {
        String rawOrder = prefs.getString(KEY_LAB_TOOL_ORDER, null);
        List<String> order = Collections.emptyList();
        if (rawOrder != null && !rawOrder.isEmpty()) {
            List<String> parsed = new ArrayList<>();
            for (String part : rawOrder.split(",")) {
                String t = part.trim();
                if (!t.isEmpty()) parsed.add(t);
            }
            order = Collections.unmodifiableList(parsed);
        }
        return new UserSettings(
            ThemeMode.fromStorage(prefs.getString(KEY_THEME_MODE, null)),
            LanguageMode.fromStorage(prefs.getString(KEY_LANGUAGE_MODE, null)),
            AppSkin.resolve(prefs.getString(KEY_SKIN, null)),
            ReaderFontRatio.fromRatio(prefs.getInt(KEY_READER_FONT_RATIO, ReaderFontRatio.MEDIUM.ratio)),
            QuoteColorScheme.fromStorage(prefs.getString(KEY_QUOTE_COLOR_SCHEME, null)),
            order
        );
    }

    @Nullable
    private String readCookie() {
        String raw = prefs.getString(KEY_WAN_AUTH_COOKIE_JAR, null);
        return (raw == null || raw.isBlank()) ? null : raw;
    }

    @NonNull @Override public StateHolder<UserSettings> getUserSettings() { return settingsState.asStateHolder(); }
    @NonNull @Override public StateHolder<String> getSessionCookieJarStream() { return cookieState.asStateHolder(); }
    @Nullable @Override public String getSessionCookieJar() { return cookieState.getValue(); }

    @Override
    public void setSessionCookieJar(@Nullable String cookieJar) {
        SharedPreferences.Editor editor = prefs.edit();
        if (cookieJar == null || cookieJar.isBlank()) {
            editor.remove(KEY_WAN_AUTH_COOKIE_JAR);
        } else {
            editor.putString(KEY_WAN_AUTH_COOKIE_JAR, cookieJar);
        }
        editor.apply();
        cookieState.setValue(readCookie());
    }

    @Override
    public void clearSessionCookieJar() {
        prefs.edit().remove(KEY_WAN_AUTH_COOKIE_JAR).apply();
        cookieState.setValue(null);
    }

    @Override
    public void setThemeMode(@NonNull ThemeMode mode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.storageValue).apply();
        settingsState.setValue(readSettings());
    }

    @Override
    public void setLanguageMode(@NonNull LanguageMode mode) {
        prefs.edit().putString(KEY_LANGUAGE_MODE, mode.storageValue).apply();
        settingsState.setValue(readSettings());
    }

    @Override
    public void setSkin(@NonNull AppSkin skin) {
        prefs.edit().putString(KEY_SKIN, skin.id).apply();
        settingsState.setValue(readSettings());
    }

    @Override
    public void setReaderFontRatio(@NonNull ReaderFontRatio ratio) {
        prefs.edit().putInt(KEY_READER_FONT_RATIO, ratio.ratio).apply();
        settingsState.setValue(readSettings());
    }

    @Override
    public void setQuoteColorScheme(@NonNull QuoteColorScheme scheme) {
        prefs.edit().putString(KEY_QUOTE_COLOR_SCHEME, scheme.storageValue).apply();
        settingsState.setValue(readSettings());
    }

    @Override
    public void setLabToolOrder(@NonNull List<String> order) {
        Set<String> dedup = new LinkedHashSet<>();
        for (String item : order) {
            if (item != null) {
                String t = item.trim();
                if (!t.isEmpty()) dedup.add(t);
            }
        }
        SharedPreferences.Editor editor = prefs.edit();
        if (dedup.isEmpty()) {
            editor.remove(KEY_LAB_TOOL_ORDER);
        } else {
            editor.putString(KEY_LAB_TOOL_ORDER, String.join(",", dedup));
        }
        editor.apply();
        settingsState.setValue(readSettings());
    }
}

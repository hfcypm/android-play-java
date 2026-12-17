package com.playhm.android.core.designsystem.theme;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.LocaleList;
import android.util.TypedValue;
import androidx.annotation.AttrRes;
import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.StyleRes;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import com.playhm.android.core.designsystem.R;
import com.playhm.android.core.model.AppSkin;
import com.playhm.android.core.model.LanguageMode;
import com.playhm.android.core.model.ThemeMode;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

public final class PlayHmThemeManager {
    private PlayHmThemeManager() { }

    public static final class SkinPreviewPalette {
        @ColorInt public final int bgTop, bgMid, bgBottom, card, cardBorder, textPrimary, textSecondary, accent;
        public SkinPreviewPalette(int bgTop, int bgMid, int bgBottom, int card, int cardBorder,
                                  int textPrimary, int textSecondary, int accent) {
            this.bgTop = bgTop; this.bgMid = bgMid; this.bgBottom = bgBottom; this.card = card;
            this.cardBorder = cardBorder; this.textPrimary = textPrimary; this.textSecondary = textSecondary; this.accent = accent;
        }
    }

    @StyleRes
    public static int skinOverlayResId(@NonNull AppSkin skin) {
        return switch (skin) {
            case NONE -> R.style.ThemeOverlay_PlayHM_Skin_None;
            case SPRING_FESTIVAL -> R.style.ThemeOverlay_PlayHM_Skin_SpringFestival;
            case CHRISTMAS -> R.style.ThemeOverlay_PlayHM_Skin_Christmas;
            case HALLOWEEN -> R.style.ThemeOverlay_PlayHM_Skin_Halloween;
            case MID_AUTUMN -> R.style.ThemeOverlay_PlayHM_Skin_MidAutumn;
            case QIXI -> R.style.ThemeOverlay_PlayHM_Skin_Qixi;
            case DUANWU -> R.style.ThemeOverlay_PlayHM_Skin_Duanwu;
        };
    }

    public static void applyThemeMode(@NonNull ThemeMode mode) {
        int target = switch (mode) {
            case SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
            case LIGHT -> AppCompatDelegate.MODE_NIGHT_NO;
            case DARK -> AppCompatDelegate.MODE_NIGHT_YES;
        };
        if (AppCompatDelegate.getDefaultNightMode() != target) AppCompatDelegate.setDefaultNightMode(target);
    }

    public static void applyLanguageMode(@NonNull LanguageMode mode) {
        LocaleListCompat target = localeListFor(mode);
        if (!AppCompatDelegate.getApplicationLocales().toLanguageTags().equals(target.toLanguageTags())) {
            AppCompatDelegate.setApplicationLocales(target);
        }
    }

    @SuppressWarnings("deprecation")
    public static void syncContextResourcesLocale(@NonNull Context context, @NonNull LanguageMode mode) {
        Locale locale = (mode != LanguageMode.SYSTEM && !mode.languageTag.isEmpty())
            ? Locale.forLanguageTag(mode.languageTag)
            : resolveSystemLocale();
        Locale.setDefault(locale);
        Set<Context> targets = new LinkedHashSet<>();
        targets.add(context);
        if (context.getApplicationContext() != null) targets.add(context.getApplicationContext());
        for (Context target : targets) {
            Resources res = target.getResources();
            Configuration config = new Configuration(res.getConfiguration());
            config.setLocale(locale);
            config.setLayoutDirection(locale);
            res.updateConfiguration(config, res.getDisplayMetrics());
        }
    }

    @NonNull
    public static LocaleListCompat localeListFor(@NonNull LanguageMode mode) {
        return (mode == LanguageMode.SYSTEM || mode.languageTag.isEmpty())
            ? LocaleListCompat.getEmptyLocaleList() : LocaleListCompat.forLanguageTags(mode.languageTag);
    }

    private static Locale resolveSystemLocale() {
        LocaleList sys = Resources.getSystem().getConfiguration().getLocales();
        return !sys.isEmpty() ? sys.get(0) : Locale.getDefault();
    }

    public static boolean isDarkTheme(@NonNull Context context) {
        return (context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    @ColorInt
    public static int resolveAttrColor(@NonNull Context context, @AttrRes int attrRes) {
        TypedValue tv = new TypedValue();
        if (!context.getTheme().resolveAttribute(attrRes, tv, true)) return 0;
        return tv.resourceId != 0 ? context.getColor(tv.resourceId) : tv.data;
    }

    private static SkinPreviewPalette pal(Context c, int bt, int bm, int bb, int card, int cb, int tp, int ts, int ac) {
        return new SkinPreviewPalette(c.getColor(bt), c.getColor(bm), c.getColor(bb), c.getColor(card),
            c.getColor(cb), c.getColor(tp), c.getColor(ts), c.getColor(ac));
    }

    @NonNull
    public static SkinPreviewPalette previewPalette(@NonNull Context c, @NonNull AppSkin skin) {
        boolean d = isDarkTheme(c);
        return switch (skin) {
            case NONE -> !d
                ? pal(c, R.color.pal_classic_light_bg_top, R.color.pal_classic_light_bg_mid, R.color.pal_classic_light_bg_bottom, R.color.pal_classic_light_card, R.color.pal_classic_light_card_border, R.color.pal_classic_light_text_primary, R.color.pal_classic_light_text_secondary, R.color.pal_classic_light_accent)
                : pal(c, R.color.pal_classic_dark_bg_top, R.color.pal_classic_dark_bg_mid, R.color.pal_classic_dark_bg_bottom, R.color.pal_classic_dark_card, R.color.pal_classic_dark_card_border, R.color.pal_classic_dark_text_primary, R.color.pal_classic_dark_text_secondary, R.color.pal_classic_dark_accent);
            case SPRING_FESTIVAL -> !d
                ? pal(c, R.color.pal_spring_light_bg_top, R.color.pal_spring_light_bg_mid, R.color.pal_spring_light_bg_bottom, R.color.pal_spring_light_card, R.color.pal_spring_light_card_border, R.color.pal_spring_light_text_primary, R.color.pal_spring_light_text_secondary, R.color.pal_spring_light_accent)
                : pal(c, R.color.pal_spring_dark_bg_top, R.color.pal_spring_dark_bg_mid, R.color.pal_spring_dark_bg_bottom, R.color.pal_spring_dark_card, R.color.pal_spring_dark_card_border, R.color.pal_spring_dark_text_primary, R.color.pal_spring_dark_text_secondary, R.color.pal_spring_dark_accent);
            case CHRISTMAS -> !d
                ? pal(c, R.color.pal_xmas_light_bg_top, R.color.pal_xmas_light_bg_mid, R.color.pal_xmas_light_bg_bottom, R.color.pal_xmas_light_card, R.color.pal_xmas_light_card_border, R.color.pal_xmas_light_text_primary, R.color.pal_xmas_light_text_secondary, R.color.pal_xmas_light_accent)
                : pal(c, R.color.pal_xmas_dark_bg_top, R.color.pal_xmas_dark_bg_mid, R.color.pal_xmas_dark_bg_bottom, R.color.pal_xmas_dark_card, R.color.pal_xmas_dark_card_border, R.color.pal_xmas_dark_text_primary, R.color.pal_xmas_dark_text_secondary, R.color.pal_xmas_dark_accent);
            case HALLOWEEN -> !d
                ? pal(c, R.color.pal_halloween_light_bg_top, R.color.pal_halloween_light_bg_mid, R.color.pal_halloween_light_bg_bottom, R.color.pal_halloween_light_card, R.color.pal_halloween_light_card_border, R.color.pal_halloween_light_text_primary, R.color.pal_halloween_light_text_secondary, R.color.pal_halloween_light_accent)
                : pal(c, R.color.pal_halloween_dark_bg_top, R.color.pal_halloween_dark_bg_mid, R.color.pal_halloween_dark_bg_bottom, R.color.pal_halloween_dark_card, R.color.pal_halloween_dark_card_border, R.color.pal_halloween_dark_text_primary, R.color.pal_halloween_dark_text_secondary, R.color.pal_halloween_dark_accent);
            case MID_AUTUMN -> !d
                ? pal(c, R.color.pal_midautumn_light_bg_top, R.color.pal_midautumn_light_bg_mid, R.color.pal_midautumn_light_bg_bottom, R.color.pal_midautumn_light_card, R.color.pal_midautumn_light_card_border, R.color.pal_midautumn_light_text_primary, R.color.pal_midautumn_light_text_secondary, R.color.pal_midautumn_light_accent)
                : pal(c, R.color.pal_midautumn_dark_bg_top, R.color.pal_midautumn_dark_bg_mid, R.color.pal_midautumn_dark_bg_bottom, R.color.pal_midautumn_dark_card, R.color.pal_midautumn_dark_card_border, R.color.pal_midautumn_dark_text_primary, R.color.pal_midautumn_dark_text_secondary, R.color.pal_midautumn_dark_accent);
            case QIXI -> !d
                ? pal(c, R.color.pal_qixi_light_bg_top, R.color.pal_qixi_light_bg_mid, R.color.pal_qixi_light_bg_bottom, R.color.pal_qixi_light_card, R.color.pal_qixi_light_card_border, R.color.pal_qixi_light_text_primary, R.color.pal_qixi_light_text_secondary, R.color.pal_qixi_light_accent)
                : pal(c, R.color.pal_qixi_dark_bg_top, R.color.pal_qixi_dark_bg_mid, R.color.pal_qixi_dark_bg_bottom, R.color.pal_qixi_dark_card, R.color.pal_qixi_dark_card_border, R.color.pal_qixi_dark_text_primary, R.color.pal_qixi_dark_text_secondary, R.color.pal_qixi_dark_accent);
            case DUANWU -> !d
                ? pal(c, R.color.pal_duanwu_light_bg_top, R.color.pal_duanwu_light_bg_mid, R.color.pal_duanwu_light_bg_bottom, R.color.pal_duanwu_light_card, R.color.pal_duanwu_light_card_border, R.color.pal_duanwu_light_text_primary, R.color.pal_duanwu_light_text_secondary, R.color.pal_duanwu_light_accent)
                : pal(c, R.color.pal_duanwu_dark_bg_top, R.color.pal_duanwu_dark_bg_mid, R.color.pal_duanwu_dark_bg_bottom, R.color.pal_duanwu_dark_card, R.color.pal_duanwu_dark_card_border, R.color.pal_duanwu_dark_text_primary, R.color.pal_duanwu_dark_text_secondary, R.color.pal_duanwu_dark_accent);
        };
    }
}

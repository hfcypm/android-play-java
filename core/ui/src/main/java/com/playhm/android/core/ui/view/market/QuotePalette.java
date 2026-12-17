package com.playhm.android.core.ui.view.market;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.model.QuoteColorScheme;

public final class QuotePalette {
    private static final int RED_LIGHT = 0xFFF04A45, RED_DARK = 0xFFFF6B63;
    private static final int GREEN_LIGHT = 0xFF12A87C, GREEN_DARK = 0xFF2ED3A2;
    private static final int MA_YELLOW_LIGHT = 0xFFE9A227, MA_YELLOW_DARK = 0xFFF2B94B;

    public final int up, down, flat, accentLine, maYellow, grid, crosshair, textPrimary, textSecondary, textTertiary, badgeBg, neutralFill;

    public QuotePalette(int up, int down, int flat, int accentLine, int maYellow, int grid, int crosshair,
                        int textPrimary, int textSecondary, int textTertiary, int badgeBg, int neutralFill) {
        this.up = up; this.down = down; this.flat = flat; this.accentLine = accentLine;
        this.maYellow = maYellow; this.grid = grid; this.crosshair = crosshair;
        this.textPrimary = textPrimary; this.textSecondary = textSecondary;
        this.textTertiary = textTertiary; this.badgeBg = badgeBg; this.neutralFill = neutralFill;
    }

    public int forChange(@Nullable Double v) {
        if (v == null) return flat;
        if (v > 0.0) return up;
        if (v < 0.0) return down;
        return flat;
    }

    @NonNull public static QuotePalette of(@NonNull QuoteColorScheme scheme, boolean dark) {
        int red = dark ? RED_DARK : RED_LIGHT, green = dark ? GREEN_DARK : GREEN_LIGHT;
        boolean redUp = scheme == QuoteColorScheme.RED_UP;
        return new QuotePalette(
            redUp ? red : green, redUp ? green : red,
            dark ? 0xFF8C8F94 : 0xFF6B6F76,
            dark ? 0xFF6FA8FF : 0xFF2F6FE0,
            dark ? MA_YELLOW_DARK : MA_YELLOW_LIGHT,
            dark ? 0x22FFFFFF : 0x14000000,
            dark ? 0xCCFFFFFF : 0xCC000000,
            dark ? 0xFFF2F3F5 : 0xFF1B1D22,
            dark ? 0xB3F2F3F5 : 0xB31B1D22,
            dark ? 0x80F2F3F5 : 0x801B1D22,
            dark ? 0xF01F2229 : 0xF0FFFFFF,
            dark ? 0x1FFFFFFF : 0x10000000
        );
    }

    @NonNull public static QuotePalette defaults() { return of(QuoteColorScheme.RED_UP, false); }
    public static boolean isDark(@NonNull Context c) {
        return (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }
    @NonNull public static QuotePalette from(@NonNull Context c, @NonNull QuoteColorScheme s) { return of(s, isDark(c)); }
    public static int withAlpha(int color, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)), Color.red(color), Color.green(color), Color.blue(color));
    }
}

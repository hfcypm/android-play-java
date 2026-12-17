package com.playhm.android.core.ui.view.market;

import android.content.Context;
import androidx.annotation.NonNull;
import com.playhm.android.core.model.QuoteColorScheme;

public final class QuoteColors {
    private QuoteColors() { }
    @NonNull public static QuotePalette of(@NonNull QuoteColorScheme s, boolean dark) { return QuotePalette.of(s, dark); }
    @NonNull public static QuotePalette from(@NonNull Context c, @NonNull QuoteColorScheme s) { return QuotePalette.from(c, s); }
    public static int withAlpha(int color, int alpha) { return QuotePalette.withAlpha(color, alpha); }
}

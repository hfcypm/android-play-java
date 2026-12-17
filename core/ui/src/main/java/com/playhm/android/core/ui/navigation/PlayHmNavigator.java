package com.playhm.android.core.ui.navigation;

import android.content.Context;
import android.content.ContextWrapper;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.model.LanguageMode;

public interface PlayHmNavigator {
    void openArticleDetail(@NonNull String url, @NonNull String title);
    void openTreeDetail(long chapterId, @NonNull String chapterName);
    void openLogin();
    void openRegister();
    void openLabIndex();
    default void performSmoothAppearanceChange(@NonNull Runnable action) { action.run(); }
    default void applyLanguageInPlace(@NonNull LanguageMode mode) { }

    @Nullable
    static PlayHmNavigator find(@Nullable Context context) {
        Context cur = context;
        while (cur != null) {
            if (cur instanceof PlayHmNavigator nav) return nav;
            if (cur instanceof ContextWrapper cw) cur = cw.getBaseContext();
            else break;
        }
        return null;
    }
}

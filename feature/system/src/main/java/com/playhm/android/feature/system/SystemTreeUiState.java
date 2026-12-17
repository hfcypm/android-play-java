package com.playhm.android.feature.system;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.model.TreeChapter;
import java.util.*;

public final class SystemTreeUiState {
    @NonNull public final List<TreeChapter> chapters;
    public final boolean isLoading, isRefreshing;
    @Nullable public final Throwable error;
    public SystemTreeUiState(@NonNull List<TreeChapter> chapters, boolean isLoading, boolean isRefreshing, @Nullable Throwable error) {
        this.chapters = chapters; this.isLoading = isLoading; this.isRefreshing = isRefreshing; this.error = error;
    }
}

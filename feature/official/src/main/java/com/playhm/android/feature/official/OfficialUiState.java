package com.playhm.android.feature.official;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.model.*;
import java.util.*;

public final class OfficialUiState {
    @NonNull public final List<WxChapter> chapters;
    public final long selectedAccountId;
    @NonNull public final List<Article> articles;
    public final boolean isLoading, isRefreshing, isLoadingMore, hasMore;
    @Nullable public final Throwable error;
    public OfficialUiState(@NonNull List<WxChapter> chapters, long selectedAccountId, @NonNull List<Article> articles,
                           boolean isLoading, boolean isRefreshing, boolean isLoadingMore, boolean hasMore, @Nullable Throwable error) {
        this.chapters = chapters; this.selectedAccountId = selectedAccountId; this.articles = articles;
        this.isLoading = isLoading; this.isRefreshing = isRefreshing; this.isLoadingMore = isLoadingMore; this.hasMore = hasMore; this.error = error;
    }
    public static OfficialUiState initial() { return new OfficialUiState(Collections.emptyList(), -1L, Collections.emptyList(), true, false, false, true, null); }
}

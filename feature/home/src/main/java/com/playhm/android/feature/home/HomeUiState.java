package com.playhm.android.feature.home;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.model.Article;
import com.playhm.android.core.model.Banner;
import java.util.*;

public final class HomeUiState {
    @NonNull public final List<Banner> banners;
    @NonNull public final List<Article> articles;
    public final boolean isInitialLoading, isRefreshing, isLoadingMore, hasMore;
    @Nullable public final Throwable error;

    public HomeUiState(@NonNull List<Banner> banners, @NonNull List<Article> articles,
                       boolean isInitialLoading, boolean isRefreshing, boolean isLoadingMore, boolean hasMore, @Nullable Throwable error) {
        this.banners = banners; this.articles = articles; this.isInitialLoading = isInitialLoading;
        this.isRefreshing = isRefreshing; this.isLoadingMore = isLoadingMore; this.hasMore = hasMore; this.error = error;
    }
    public static HomeUiState initial() { return new HomeUiState(Collections.emptyList(), Collections.emptyList(), true, false, false, true, null); }
}

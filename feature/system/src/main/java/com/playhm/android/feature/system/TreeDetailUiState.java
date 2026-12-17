package com.playhm.android.feature.system;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.model.*;
import java.util.*;

public final class TreeDetailUiState {
    @NonNull public final String chapterTitle;
    @NonNull public final List<TreeSection> sections;
    public final long selectedCid;
    public final boolean noSubSections, isLoading, isRefreshing, isLoadingMore, hasMore;
    @NonNull public final List<Article> articles;
    @Nullable public final Throwable error;
    public TreeDetailUiState(@NonNull String chapterTitle, @NonNull List<TreeSection> sections, long selectedCid, boolean noSubSections,
                             @NonNull List<Article> articles, boolean isLoading, boolean isRefreshing, boolean isLoadingMore, boolean hasMore, @Nullable Throwable error) {
        this.chapterTitle = chapterTitle; this.sections = sections; this.selectedCid = selectedCid; this.noSubSections = noSubSections;
        this.articles = articles; this.isLoading = isLoading; this.isRefreshing = isRefreshing; this.isLoadingMore = isLoadingMore; this.hasMore = hasMore; this.error = error;
    }
}

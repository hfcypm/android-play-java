package com.playhm.android.feature.project;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.model.ProjectItem;
import com.playhm.android.core.model.ProjectTab;
import java.util.*;

public final class ProjectUiState {
    @NonNull public final List<ProjectTab> tabs;
    public final long selectedCid;
    @NonNull public final List<ProjectItem> projects;
    public final boolean isLoading, isRefreshing, isLoadingMore, hasMore;
    @Nullable public final Throwable error;
    public ProjectUiState(@NonNull List<ProjectTab> tabs, long selectedCid, @NonNull List<ProjectItem> projects,
                          boolean isLoading, boolean isRefreshing, boolean isLoadingMore, boolean hasMore, @Nullable Throwable error) {
        this.tabs = tabs; this.selectedCid = selectedCid; this.projects = projects;
        this.isLoading = isLoading; this.isRefreshing = isRefreshing; this.isLoadingMore = isLoadingMore; this.hasMore = hasMore; this.error = error;
    }
    public static ProjectUiState initial() { return new ProjectUiState(Collections.emptyList(), -1L, Collections.emptyList(), true, false, false, true, null); }
}

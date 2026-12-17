package com.playhm.android.core.domain.repository;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.model.PageData;
import com.playhm.android.core.model.ProjectItem;
import com.playhm.android.core.model.ProjectTab;
import java.util.List;

public interface ProjectRepository {
    @NonNull AppResult<List<ProjectTab>> getProjectTabs(boolean forceRefresh);
    @NonNull default AppResult<List<ProjectTab>> getProjectTabs() { return getProjectTabs(false); }
    @NonNull AppResult<PageData<ProjectItem>> getProjectArticles(long cid, int page, boolean forceRefresh);
    @NonNull default AppResult<PageData<ProjectItem>> getProjectArticles(long cid, int page) { return getProjectArticles(cid, page, false); }
}

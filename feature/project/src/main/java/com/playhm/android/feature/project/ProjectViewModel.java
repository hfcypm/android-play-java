package com.playhm.android.feature.project;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import com.playhm.android.core.common.async.EventHolder;
import com.playhm.android.core.common.async.PlayHmExecutors;
import com.playhm.android.core.common.async.StateHolder;
import com.playhm.android.core.common.async.TaskScope;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.ProjectRepository;
import com.playhm.android.core.domain.usecase.RecordArticleVisitUseCase;
import com.playhm.android.core.model.PageData;
import com.playhm.android.core.model.ProjectItem;
import com.playhm.android.core.model.ProjectTab;
import com.playhm.android.core.ui.paging.TabbedFeed;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.List;
import javax.inject.Inject;

@HiltViewModel
public class ProjectViewModel extends ViewModel {
    private final RecordArticleVisitUseCase recordVisit;
    private final TaskScope visits;
    private final TabbedFeed<ProjectTab, ProjectItem> feed;
    public final StateHolder<ProjectUiState> uiState;
    public final EventHolder<Throwable> errors;

    @Inject
    public ProjectViewModel(ProjectRepository repo, RecordArticleVisitUseCase recordVisit, PlayHmExecutors executors) {
        this.recordVisit = recordVisit;
        visits = new TaskScope(executors);
        feed = new TabbedFeed<>(executors, new TabbedFeed.Source<ProjectTab, ProjectItem>() {
            @Override public AppResult<List<ProjectTab>> loadTabs(boolean force) {
                return repo.getProjectTabs(force);
            }

            @Override public AppResult<PageData<ProjectItem>> loadPage(long cid, int page, boolean force) {
                return repo.getProjectArticles(cid, page, force);
            }
        }, 1, tab -> tab.id, item -> item.id);
        uiState = feed.state(s -> new ProjectUiState(s.tabs(), s.tabId(), s.items(), s.isLoading(),
            s.isRefreshing(), s.isAppending(), s.hasMore(), s.error()));
        errors = feed.errors();
        loadTabs(false);
    }

    public void loadTabs(boolean force) { feed.loadTabs(force); }
    public void selectTab(long cid) { feed.selectTab(cid); }
    public void refresh() { feed.refresh(); }
    public void retry() { feed.retry(); }
    public void loadMore() { feed.loadMore(); }

    public void onProjectClicked(@NonNull ProjectItem item) {
        visits.launchIo(() -> recordVisit.invoke(item.link, item.title));
    }

    @Override protected void onCleared() {
        feed.close();
        visits.cancelAll();
        super.onCleared();
    }
}

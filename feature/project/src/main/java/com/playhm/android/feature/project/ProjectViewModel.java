package com.playhm.android.feature.project;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.ProjectRepository;
import com.playhm.android.core.domain.usecase.RecordArticleVisitUseCase;
import com.playhm.android.core.model.*;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import javax.inject.Inject;

@HiltViewModel
public class ProjectViewModel extends ViewModel {
    private final ProjectRepository repo;
    private final RecordArticleVisitUseCase recordVisit;
    private final PlayHmExecutors executors;
    private final TaskScope scope = new TaskScope();
    private final MutableStateHolder<ProjectUiState> _uiState = new MutableStateHolder<>(ProjectUiState.initial());
    public final StateHolder<ProjectUiState> uiState = _uiState;
    private final MutableEventHolder<Throwable> _errors = new MutableEventHolder<>();
    public final EventHolder<Throwable> errors = _errors;
    private volatile int currentPage = 1;
    private final AtomicInteger listSeq = new AtomicInteger();

    @Inject
    public ProjectViewModel(ProjectRepository repo, RecordArticleVisitUseCase recordVisit, PlayHmExecutors executors) {
        this.repo = repo; this.recordVisit = recordVisit; this.executors = executors;
        loadTabs(false);
    }

    public void loadTabs(boolean force) {
        _uiState.update(s -> new ProjectUiState(s.tabs, s.selectedCid, s.projects, s.tabs.isEmpty(), s.isRefreshing, s.isLoadingMore, s.hasMore, null));
        scope.submit(executors.io, () -> {
            AppResult<List<ProjectTab>> res = repo.getProjectTabs(force);
            if (res instanceof AppResult.Success<List<ProjectTab>> ok) {
                List<ProjectTab> tabs = ok.data;
                long cur = _uiState.getValue().selectedCid;
                long cid = tabs.stream().anyMatch(t -> t.id == cur) ? cur : (tabs.isEmpty() ? -1L : tabs.get(0).id);
                _uiState.update(s -> new ProjectUiState(tabs, cid, s.projects, cid != -1L && s.projects.isEmpty(), cid == -1L ? false : s.isRefreshing, false, s.hasMore, null));
                if (cid != -1L) loadFirstPage(cid, force);
            } else if (res instanceof AppResult.Error<List<ProjectTab>> err) {
                _uiState.update(s -> new ProjectUiState(s.tabs, s.selectedCid, s.projects, false, false, false, s.hasMore, err.error));
            }
        });
    }

    public void selectTab(long cid) {
        if (cid == _uiState.getValue().selectedCid && !_uiState.getValue().projects.isEmpty()) return;
        _uiState.update(s -> new ProjectUiState(s.tabs, cid, Collections.emptyList(), true, false, false, true, null));
        loadFirstPage(cid, false);
    }

    public void refresh() {
        _uiState.update(s -> new ProjectUiState(s.tabs, s.selectedCid, s.projects, s.isLoading, true, false, s.hasMore, null));
        loadTabs(true);
    }

    public void retry() {
        ProjectUiState s = _uiState.getValue();
        if (s.tabs.isEmpty() || s.selectedCid == -1L) loadTabs(true);
        else { _uiState.update(x -> new ProjectUiState(x.tabs, x.selectedCid, x.projects, true, false, false, x.hasMore, null)); loadFirstPage(s.selectedCid, true); }
    }

    private void loadFirstPage(long cid, boolean force) {
        int seq = listSeq.incrementAndGet();
        scope.submit(executors.io, () -> {
            AppResult<PageData<ProjectItem>> res = repo.getProjectArticles(cid, 1, force);
            if (listSeq.get() != seq) return;
            if (res instanceof AppResult.Success<PageData<ProjectItem>> ok) {
                currentPage = 1;
                _uiState.update(s -> new ProjectUiState(s.tabs, s.selectedCid, ok.data.items, false, false, false, ok.data.hasNextPage(), null));
            } else if (res instanceof AppResult.Error<PageData<ProjectItem>> err) {
                boolean had = !_uiState.getValue().projects.isEmpty();
                _uiState.update(s -> new ProjectUiState(s.tabs, s.selectedCid, s.projects, false, false, false, s.hasMore, s.projects.isEmpty() ? err.error : null));
                if (had) _errors.emit(err.error);
            }
        });
    }

    public void loadMore() {
        ProjectUiState s = _uiState.getValue();
        if (s.selectedCid == -1L || s.isLoading || s.isRefreshing || s.isLoadingMore || !s.hasMore) return;
        int next = currentPage + 1;
        _uiState.update(x -> new ProjectUiState(x.tabs, x.selectedCid, x.projects, false, false, true, x.hasMore, null));
        scope.submit(executors.io, () -> {
            AppResult<PageData<ProjectItem>> res = repo.getProjectArticles(s.selectedCid, next, false);
            if (res instanceof AppResult.Success<PageData<ProjectItem>> ok) {
                currentPage = next;
                _uiState.update(x -> {
                    Map<Long, ProjectItem> m = new LinkedHashMap<>();
                    for (ProjectItem p : x.projects) m.put(p.id, p);
                    for (ProjectItem p : ok.data.items) m.putIfAbsent(p.id, p);
                    return new ProjectUiState(x.tabs, x.selectedCid, new ArrayList<>(m.values()), false, false, false, ok.data.hasNextPage(), null);
                });
            } else if (res instanceof AppResult.Error<PageData<ProjectItem>> err) {
                _uiState.update(x -> new ProjectUiState(x.tabs, x.selectedCid, x.projects, false, false, false, x.hasMore, null));
                _errors.emit(err.error);
            }
        });
    }

    public void onProjectClicked(@NonNull ProjectItem item) { scope.submit(executors.io, () -> recordVisit.invoke(item.link, item.title)); }
    @Override protected void onCleared() { scope.cancelAll(); super.onCleared(); }
}

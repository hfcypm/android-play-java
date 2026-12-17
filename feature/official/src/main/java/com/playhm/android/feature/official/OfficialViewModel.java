package com.playhm.android.feature.official;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.OfficialRepository;
import com.playhm.android.core.domain.usecase.RecordArticleVisitUseCase;
import com.playhm.android.core.model.*;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import javax.inject.Inject;

@HiltViewModel
public class OfficialViewModel extends ViewModel {
    private final OfficialRepository repo;
    private final RecordArticleVisitUseCase recordVisit;
    private final PlayHmExecutors executors;
    private final TaskScope scope = new TaskScope();
    private final MutableStateHolder<OfficialUiState> _uiState = new MutableStateHolder<>(OfficialUiState.initial());
    public final StateHolder<OfficialUiState> uiState = _uiState;
    private final MutableEventHolder<Throwable> _errors = new MutableEventHolder<>();
    public final EventHolder<Throwable> errors = _errors;
    private volatile int currentPage = 1;
    private final AtomicInteger listSeq = new AtomicInteger();

    @Inject
    public OfficialViewModel(OfficialRepository repo, RecordArticleVisitUseCase recordVisit, PlayHmExecutors executors) {
        this.repo = repo; this.recordVisit = recordVisit; this.executors = executors;
        loadChapters(false);
    }

    public void loadChapters(boolean force) {
        _uiState.update(s -> new OfficialUiState(s.chapters, s.selectedAccountId, s.articles, s.chapters.isEmpty(), s.isRefreshing, s.isLoadingMore, s.hasMore, null));
        scope.submit(executors.io, () -> {
            AppResult<List<WxChapter>> res = repo.getWxChapters(force);
            if (res instanceof AppResult.Success<List<WxChapter>> ok) {
                List<WxChapter> chs = ok.data;
                long cur = _uiState.getValue().selectedAccountId;
                long id = chs.stream().anyMatch(c -> c.id == cur) ? cur : (chs.isEmpty() ? -1L : chs.get(0).id);
                _uiState.update(s -> new OfficialUiState(chs, id, s.articles, id != -1L && s.articles.isEmpty(), id != -1L && s.isRefreshing, false, s.hasMore, null));
                if (id != -1L) loadFirstPage(id, force);
            } else if (res instanceof AppResult.Error<List<WxChapter>> err) {
                _uiState.update(s -> new OfficialUiState(s.chapters, s.selectedAccountId, s.articles, false, false, false, s.hasMore, err.error));
            }
        });
    }

    public void selectAccount(long id) {
        if (id == _uiState.getValue().selectedAccountId && !_uiState.getValue().articles.isEmpty()) return;
        _uiState.update(s -> new OfficialUiState(s.chapters, id, Collections.emptyList(), true, false, false, true, null));
        loadFirstPage(id, false);
    }

    public void refresh() {
        _uiState.update(s -> new OfficialUiState(s.chapters, s.selectedAccountId, s.articles, s.isLoading, true, false, s.hasMore, null));
        loadChapters(true);
    }

    public void retry() {
        OfficialUiState s = _uiState.getValue();
        if (s.chapters.isEmpty() || s.selectedAccountId == -1L) loadChapters(true);
        else { _uiState.update(x -> new OfficialUiState(x.chapters, x.selectedAccountId, x.articles, true, false, false, x.hasMore, null)); loadFirstPage(s.selectedAccountId, true); }
    }

    private void loadFirstPage(long id, boolean force) {
        int seq = listSeq.incrementAndGet();
        scope.submit(executors.io, () -> {
            AppResult<PageData<Article>> res = repo.getWxArticles(id, 1, force);
            if (listSeq.get() != seq) return;
            if (res instanceof AppResult.Success<PageData<Article>> ok) {
                currentPage = 1;
                _uiState.update(s -> new OfficialUiState(s.chapters, s.selectedAccountId, ok.data.items, false, false, false, ok.data.hasNextPage(), null));
            } else if (res instanceof AppResult.Error<PageData<Article>> err) {
                boolean had = !_uiState.getValue().articles.isEmpty();
                _uiState.update(s -> new OfficialUiState(s.chapters, s.selectedAccountId, s.articles, false, false, false, s.hasMore, s.articles.isEmpty() ? err.error : null));
                if (had) _errors.emit(err.error);
            }
        });
    }

    public void loadMore() {
        OfficialUiState s = _uiState.getValue();
        if (s.selectedAccountId == -1L || s.isLoading || s.isRefreshing || s.isLoadingMore || !s.hasMore) return;
        int next = currentPage + 1;
        _uiState.update(x -> new OfficialUiState(x.chapters, x.selectedAccountId, x.articles, false, false, true, x.hasMore, null));
        scope.submit(executors.io, () -> {
            AppResult<PageData<Article>> res = repo.getWxArticles(s.selectedAccountId, next, false);
            if (res instanceof AppResult.Success<PageData<Article>> ok) {
                currentPage = next;
                _uiState.update(x -> {
                    Map<Long, Article> m = new LinkedHashMap<>();
                    for (Article a : x.articles) m.put(a.id, a);
                    for (Article a : ok.data.items) m.putIfAbsent(a.id, a);
                    return new OfficialUiState(x.chapters, x.selectedAccountId, new ArrayList<>(m.values()), false, false, false, ok.data.hasNextPage(), null);
                });
            } else if (res instanceof AppResult.Error<PageData<Article>> err) {
                _uiState.update(x -> new OfficialUiState(x.chapters, x.selectedAccountId, x.articles, false, false, false, x.hasMore, null));
                _errors.emit(err.error);
            }
        });
    }

    public void onArticleClicked(@NonNull Article a) { scope.submit(executors.io, () -> recordVisit.invoke(a.link, a.title)); }
    @Override protected void onCleared() { scope.cancelAll(); super.onCleared(); }
}

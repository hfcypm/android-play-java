package com.playhm.android.feature.system;

import androidx.annotation.NonNull;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.SystemRepository;
import com.playhm.android.core.domain.usecase.RecordArticleVisitUseCase;
import com.playhm.android.core.model.*;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import javax.inject.Inject;

@HiltViewModel
public class TreeDetailViewModel extends ViewModel {
    private static final class Cached { final List<Article> a; final int p; final boolean m; Cached(List<Article> a, int p, boolean m) { this.a=a; this.p=p; this.m=m; } }
    private final long chapterId;
    private final String initialTitle;
    private final SystemRepository repo;
    private final RecordArticleVisitUseCase recordVisit;
    private final PlayHmExecutors executors;
    private final TaskScope scope = new TaskScope();
    private final MutableStateHolder<TreeDetailUiState> _uiState;
    public final StateHolder<TreeDetailUiState> uiState;
    private final Map<Long, Cached> cache = new ConcurrentHashMap<>();
    private final AtomicInteger loadSeq = new AtomicInteger();

    @Inject public TreeDetailViewModel(SavedStateHandle sh, SystemRepository repo, RecordArticleVisitUseCase recordVisit, PlayHmExecutors executors) {
        Long id = sh.get(TreeDetailActivity.EXTRA_CID); String title = sh.get(TreeDetailActivity.EXTRA_NAME);
        this.chapterId = id != null ? id : -1L; this.initialTitle = title != null ? title : "";
        this.repo = repo; this.recordVisit = recordVisit; this.executors = executors;
        _uiState = new MutableStateHolder<>(new TreeDetailUiState(initialTitle, Collections.emptyList(), -1L, false, Collections.emptyList(), true, false, false, true, null));
        uiState = _uiState;
        initChapter();
    }

    private void initChapter() {
        if (chapterId <= 0L) {
            _uiState.update(s -> new TreeDetailUiState(s.chapterTitle, s.sections, s.selectedCid, true, s.articles, false, false, false, false, null));
            return;
        }
        _uiState.update(s -> new TreeDetailUiState(s.chapterTitle, s.sections, s.selectedCid, s.noSubSections, s.articles, true, false, false, s.hasMore, null));
        scope.submit(executors.io, () -> {
            AppResult<TreeChapter> res = repo.getChapterById(chapterId, false);
            if (res instanceof AppResult.Success<TreeChapter> ok) {
                TreeChapter ch = ok.data;
                if (ch != null) {
                    String t = !ch.name.isBlank() ? ch.name : initialTitle;
                    if (ch.sections.isEmpty()) _uiState.setValue(new TreeDetailUiState(t, Collections.emptyList(), -1L, true, Collections.emptyList(), false, false, false, false, null));
                    else {
                        long first = ch.sections.get(0).id;
                        _uiState.update(s -> new TreeDetailUiState(t, ch.sections, first, false, s.articles, s.isLoading, false, false, true, null));
                        loadFirst(first, false);
                    }
                } else {
                    _uiState.update(s -> new TreeDetailUiState(s.chapterTitle, s.sections, chapterId, false, s.articles, s.isLoading, false, false, true, null));
                    loadFirst(chapterId, false);
                }
            } else if (res instanceof AppResult.Error<TreeChapter> err) {
                _uiState.update(s -> new TreeDetailUiState(s.chapterTitle, s.sections, s.selectedCid, false, s.articles, false, false, false, s.hasMore, err.error));
            }
        });
    }

    public void selectSection(long cid) {
        if (cid == _uiState.getValue().selectedCid && !_uiState.getValue().articles.isEmpty()) return;
        Cached c = cache.get(cid);
        if (c != null) {
            loadSeq.incrementAndGet();
            _uiState.update(s -> new TreeDetailUiState(s.chapterTitle, s.sections, cid, false, c.a, false, false, false, c.m, null));
        } else {
            _uiState.update(s -> new TreeDetailUiState(s.chapterTitle, s.sections, cid, false, Collections.emptyList(), true, false, false, true, null));
            loadFirst(cid, false);
        }
    }

    public void refreshCurrentSection() {
        long cid = _uiState.getValue().selectedCid;
        if (cid <= 0L) { initChapter(); return; }
        _uiState.update(s -> new TreeDetailUiState(s.chapterTitle, s.sections, s.selectedCid, false, s.articles, s.isLoading, true, false, s.hasMore, null));
        loadFirst(cid, true);
    }

    private void loadFirst(long cid, boolean force) {
        int seq = loadSeq.incrementAndGet();
        scope.submit(executors.io, () -> {
            AppResult<PageData<Article>> res = repo.getTreeArticles(cid, 0, force);
            if (loadSeq.get() != seq) return;
            if (res instanceof AppResult.Success<PageData<Article>> ok) {
                cache.put(cid, new Cached(ok.data.items, 0, ok.data.hasNextPage()));
                _uiState.update(s -> new TreeDetailUiState(s.chapterTitle, s.sections, s.selectedCid, false, ok.data.items, false, false, false, ok.data.hasNextPage(), null));
            } else if (res instanceof AppResult.Error<PageData<Article>> err) {
                _uiState.update(s -> new TreeDetailUiState(s.chapterTitle, s.sections, s.selectedCid, false, s.articles, false, false, false, s.hasMore, s.articles.isEmpty() ? err.error : null));
            }
        });
    }

    public void loadMore() {
        TreeDetailUiState s = _uiState.getValue(); long cid = s.selectedCid; Cached c = cache.get(cid);
        if (cid <= 0L || c == null || s.isLoading || s.isRefreshing || s.isLoadingMore || !s.hasMore) return;
        int next = c.p + 1;
        _uiState.update(x -> new TreeDetailUiState(x.chapterTitle, x.sections, x.selectedCid, false, x.articles, false, false, true, x.hasMore, null));
        scope.submit(executors.io, () -> {
            AppResult<PageData<Article>> res = repo.getTreeArticles(cid, next, false);
            if (res instanceof AppResult.Success<PageData<Article>> ok) {
                Map<Long, Article> m = new LinkedHashMap<>();
                for (Article a : c.a) m.put(a.id, a);
                for (Article a : ok.data.items) m.putIfAbsent(a.id, a);
                List<Article> merged = new ArrayList<>(m.values());
                cache.put(cid, new Cached(merged, next, ok.data.hasNextPage()));
                if (_uiState.getValue().selectedCid == cid) {
                    _uiState.update(x -> new TreeDetailUiState(x.chapterTitle, x.sections, x.selectedCid, false, merged, false, false, false, ok.data.hasNextPage(), null));
                }
            } else _uiState.update(x -> new TreeDetailUiState(x.chapterTitle, x.sections, x.selectedCid, false, x.articles, false, false, false, x.hasMore, null));
        });
    }

    public void onArticleClicked(@NonNull Article a) { scope.submit(executors.io, () -> recordVisit.invoke(a.link, a.title)); }
    @Override protected void onCleared() { scope.cancelAll(); super.onCleared(); }
}

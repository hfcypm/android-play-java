package com.playhm.android.feature.home;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.*;
import com.playhm.android.core.domain.usecase.RecordArticleVisitUseCase;
import com.playhm.android.core.model.*;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.*;
import java.util.concurrent.Future;
import javax.inject.Inject;

@HiltViewModel
public class HomeViewModel extends ViewModel {
    private final HomeRepository homeRepository;
    private final MineRepository mineRepository;
    private final AuthRepository authRepository;
    private final RecordArticleVisitUseCase recordArticleVisitUseCase;
    private final PlayHmExecutors executors;
    private final TaskScope scope = new TaskScope();
    private final MutableStateHolder<HomeUiState> _uiState = new MutableStateHolder<>(HomeUiState.initial());
    public final StateHolder<HomeUiState> uiState = _uiState;
    private final MutableEventHolder<HomeUiEvent> _events = new MutableEventHolder<>();
    public final EventHolder<HomeUiEvent> events = _events;
    private volatile int currentPage = 0;

    @Inject
    public HomeViewModel(HomeRepository homeRepository, MineRepository mineRepository, AuthRepository authRepository,
                         RecordArticleVisitUseCase recordArticleVisitUseCase, PlayHmExecutors executors) {
        this.homeRepository = homeRepository; this.mineRepository = mineRepository; this.authRepository = authRepository;
        this.recordArticleVisitUseCase = recordArticleVisitUseCase; this.executors = executors;
        loadInitial(false);
    }

    public void refresh() { loadInitial(true); }

    public void loadInitial(boolean forceRefresh) {
        _uiState.update(s -> new HomeUiState(s.banners, s.articles, s.articles.isEmpty() && !forceRefresh, forceRefresh, s.isLoadingMore, s.hasMore, null));
        scope.submit(executors.io, () -> {
            Future<AppResult<List<Banner>>> bf = executors.io.submit(() -> homeRepository.getBanners(forceRefresh));
            AppResult<PageData<Article>> ar = homeRepository.getHomeArticles(0, forceRefresh);
            List<Banner> banners = _uiState.getValue().banners;
            try {
                AppResult<List<Banner>> br = bf.get();
                if (br instanceof AppResult.Success<List<Banner>> ok) banners = ok.data;
            } catch (Exception ignored) { }
            final List<Banner> fb = banners;
            if (ar instanceof AppResult.Success<PageData<Article>> ok) {
                currentPage = 0;
                _uiState.setValue(new HomeUiState(fb, ok.data.items, false, false, false, ok.data.hasNextPage(), null));
            } else if (ar instanceof AppResult.Error<PageData<Article>> err) {
                boolean had = !_uiState.getValue().articles.isEmpty();
                _uiState.update(s -> new HomeUiState(fb, s.articles, false, false, false, s.hasMore, s.articles.isEmpty() ? err.error : null));
                if (had) _events.emit(new HomeUiEvent.ShowMessage(err.error, null));
            }
        });
    }

    public void loadMore() {
        HomeUiState cur = _uiState.getValue();
        if (cur.isInitialLoading || cur.isRefreshing || cur.isLoadingMore || !cur.hasMore) return;
        int next = currentPage + 1;
        _uiState.update(s -> new HomeUiState(s.banners, s.articles, false, false, true, s.hasMore, null));
        scope.submit(executors.io, () -> {
            AppResult<PageData<Article>> res = homeRepository.getHomeArticles(next, false);
            if (res instanceof AppResult.Success<PageData<Article>> ok) {
                currentPage = next;
                _uiState.update(s -> {
                    Map<Long, Article> m = new LinkedHashMap<>();
                    for (Article a : s.articles) m.put(a.id, a);
                    for (Article a : ok.data.items) m.putIfAbsent(a.id, a);
                    return new HomeUiState(s.banners, new ArrayList<>(m.values()), false, false, false, ok.data.hasNextPage(), null);
                });
            } else if (res instanceof AppResult.Error<PageData<Article>> err) {
                _uiState.update(s -> new HomeUiState(s.banners, s.articles, false, false, false, s.hasMore, null));
                _events.emit(new HomeUiEvent.ShowMessage(err.error, null));
            }
        });
    }

    public void onArticleClicked(@NonNull Article a) { scope.submit(executors.io, () -> recordArticleVisitUseCase.invoke(a.link, a.title)); }
    public void onBannerClicked(@NonNull Banner b) { if (!b.link.isBlank()) scope.submit(executors.io, () -> recordArticleVisitUseCase.invoke(b.link, b.title)); }

    public void toggleCollect(@NonNull Article article) {
        scope.submit(executors.io, () -> {
            AppResult<Unit> res = article.collect ? mineRepository.uncollectFromFeed(article.id) : mineRepository.collectArticle(article.id);
            if (res instanceof AppResult.Success<?>) {
                boolean updated = !article.collect;
                _uiState.update(s -> {
                    List<Article> list = new ArrayList<>(s.articles.size());
                    for (Article a : s.articles) list.add(a.id == article.id ? a.withCollect(updated) : a);
                    return new HomeUiState(s.banners, list, s.isInitialLoading, s.isRefreshing, s.isLoadingMore, s.hasMore, s.error);
                });
            } else if (res instanceof AppResult.Error<Unit> err) {
                if (WanError.isNotLoggedInError(err.error)) {
                    authRepository.refreshUserInfo();
                    _events.emit(HomeUiEvent.RequireLogin.INSTANCE);
                } else _events.emit(new HomeUiEvent.ShowMessage(err.error, null));
            }
        });
    }

    @Override protected void onCleared() { scope.cancelAll(); super.onCleared(); }
}

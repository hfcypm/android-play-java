package com.playhm.android.feature.home;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.common.session.SessionFence;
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
    private final SessionFence sessions;
    private final Subscription sessionSubscription;
    private long collectGeneration; // guarded by SessionFence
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
        sessions = authRepository.sessionFence();
        collectGeneration = sessions.current();
        sessionSubscription = authRepository.getSessionState().observe(ignored -> sessions.read(() -> {
            long current = sessions.current();
            if (collectGeneration != current) {
                collectGeneration = current;
                _uiState.update(s -> {
                    if (s.articles.stream().noneMatch(a -> a.collect)) return s;
                    List<Article> cleared = new ArrayList<>(s.articles.size());
                    for (Article a : s.articles) cleared.add(a.collect ? a.withCollect(false) : a);
                    return withArticles(s, cleared);
                });
            }
            return null;
        }));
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

    private static HomeUiState withArticles(HomeUiState s, List<Article> articles) {
        return new HomeUiState(s.banners, articles, s.isInitialLoading, s.isRefreshing, s.isLoadingMore, s.hasMore, s.error);
    }

    public void toggleCollect(@NonNull Article article) {
        long generation = sessions.current();
        scope.submit(executors.io, () -> sessions.inRequest(generation, () -> {
            AppResult<Unit> result = article.collect ? mineRepository.uncollectFromFeed(article.id) : mineRepository.collectArticle(article.id);
            if (WanError.isNotLoggedInError(result.getError()) && !scope.isCancelled()) {
                long expired = authRepository.expireSession();
                sessions.commit(expired, () -> { if (!scope.isCancelled()) _events.emit(HomeUiEvent.RequireLogin.INSTANCE); });
                return null;
            }
            sessions.commit(generation, () -> {
                if (scope.isCancelled()) return;
                if (result.isSuccess()) _uiState.update(s -> {
                    List<Article> list = new ArrayList<>(s.articles.size());
                    for (Article a : s.articles) list.add(a.id == article.id ? a.withCollect(!article.collect) : a);
                    return withArticles(s, list);
                });
                else _events.emit(new HomeUiEvent.ShowMessage(result.getError(), null));
            });
            return null;
        }));
    }

    @Override protected void onCleared() { sessionSubscription.close(); scope.cancelAll(); super.onCleared(); }
}

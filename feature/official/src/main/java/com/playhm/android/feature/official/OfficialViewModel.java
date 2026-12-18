package com.playhm.android.feature.official;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import com.playhm.android.core.common.async.EventHolder;
import com.playhm.android.core.common.async.PlayHmExecutors;
import com.playhm.android.core.common.async.StateHolder;
import com.playhm.android.core.common.async.TaskScope;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.OfficialRepository;
import com.playhm.android.core.domain.usecase.RecordArticleVisitUseCase;
import com.playhm.android.core.model.Article;
import com.playhm.android.core.model.PageData;
import com.playhm.android.core.model.WxChapter;
import com.playhm.android.core.ui.paging.TabbedFeed;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.List;
import javax.inject.Inject;

@HiltViewModel
public class OfficialViewModel extends ViewModel {
    private final RecordArticleVisitUseCase recordVisit;
    private final TaskScope visits;
    private final TabbedFeed<WxChapter, Article> feed;
    public final StateHolder<OfficialUiState> uiState;
    public final EventHolder<Throwable> errors;

    @Inject
    public OfficialViewModel(OfficialRepository repo, RecordArticleVisitUseCase recordVisit, PlayHmExecutors executors) {
        this.recordVisit = recordVisit;
        visits = new TaskScope(executors);
        feed = new TabbedFeed<>(executors, new TabbedFeed.Source<WxChapter, Article>() {
            @Override public AppResult<List<WxChapter>> loadTabs(boolean force) {
                return repo.getWxChapters(force);
            }

            @Override public AppResult<PageData<Article>> loadPage(long accountId, int page, boolean force) {
                return repo.getWxArticles(accountId, page, force);
            }
        }, 1, chapter -> chapter.id, article -> article.id);
        uiState = feed.state(s -> new OfficialUiState(s.tabs(), s.tabId(), s.items(), s.isLoading(),
            s.isRefreshing(), s.isAppending(), s.hasMore(), s.error()));
        errors = feed.errors();
        loadChapters(false);
    }

    public void loadChapters(boolean force) { feed.loadTabs(force); }
    public void selectAccount(long accountId) { feed.selectTab(accountId); }
    public void refresh() { feed.refresh(); }
    public void retry() { feed.retry(); }
    public void loadMore() { feed.loadMore(); }

    public void onArticleClicked(@NonNull Article article) {
        visits.launchIo(() -> recordVisit.invoke(article.link, article.title));
    }

    @Override protected void onCleared() {
        feed.close();
        visits.cancelAll();
        super.onCleared();
    }
}

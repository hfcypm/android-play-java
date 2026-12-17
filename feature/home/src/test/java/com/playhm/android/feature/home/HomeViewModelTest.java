package com.playhm.android.feature.home;

import static org.junit.Assert.*;
import com.playhm.android.core.common.async.PlayHmExecutors;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.usecase.RecordArticleVisitUseCase;
import com.playhm.android.core.model.Article;
import com.playhm.android.core.testing.*;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class HomeViewModelTest {
    @Test public void initialLoadAndLoadMoreMergeWithDedup() {
        HomeViewModel vm = new HomeViewModel(new FakeContentRepositories.FakeHomeRepository(), new FakeMineRepository(),
            new FakeAuthRepository(), new RecordArticleVisitUseCase(new FakeHistoryRepository()), PlayHmExecutors.direct());
        assertFalse(vm.uiState.getValue().isInitialLoading);
        assertEquals(1, vm.uiState.getValue().banners.size());
        assertEquals(1, vm.uiState.getValue().articles.size());
        assertTrue(vm.uiState.getValue().hasMore);
        vm.loadMore();
        assertEquals(2, vm.uiState.getValue().articles.size());
        assertFalse(vm.uiState.getValue().hasMore);
    }

    @Test public void toggleCollectUpdatesFlagOrEmitsRequireLogin() {
        FakeMineRepository mine = new FakeMineRepository();
        HomeViewModel vm = new HomeViewModel(new FakeContentRepositories.FakeHomeRepository(), mine,
            new FakeAuthRepository(), new RecordArticleVisitUseCase(new FakeHistoryRepository()), PlayHmExecutors.direct());
        List<HomeUiEvent> events = new ArrayList<>();
        vm.events.observe(events::add);
        Article first = vm.uiState.getValue().articles.get(0);
        assertFalse(first.collect);
        vm.toggleCollect(first);
        assertTrue(vm.uiState.getValue().articles.get(0).collect);
        mine.uncollectFeedResult = new AppResult.Error<>(WanError.business(-1001, "请先登录"));
        vm.toggleCollect(vm.uiState.getValue().articles.get(0));
        assertTrue(events.contains(HomeUiEvent.RequireLogin.INSTANCE));
    }
}

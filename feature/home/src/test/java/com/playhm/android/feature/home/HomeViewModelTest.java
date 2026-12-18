package com.playhm.android.feature.home;

import static org.junit.Assert.*;
import com.playhm.android.core.common.async.PlayHmExecutors;
import com.playhm.android.core.common.async.Unit;
import com.playhm.android.core.domain.repository.AuthSessionState;
import com.playhm.android.core.model.User;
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

    @Test public void switchingAccountsClearsOldCollectFlagsAndDropsLateWrites() {
        FakeAuthRepository auth = new FakeAuthRepository(new AuthSessionState.Authenticated(user(1)));
        FakeMineRepository mine = new FakeMineRepository();
        HomeViewModel vm = new HomeViewModel(new FakeContentRepositories.FakeHomeRepository(), mine, auth,
            new RecordArticleVisitUseCase(new FakeHistoryRepository()), PlayHmExecutors.direct());
        Article article = vm.uiState.getValue().articles.get(0);
        vm.toggleCollect(article);
        assertTrue(vm.uiState.getValue().articles.get(0).collect);

        auth.emitSession(new AuthSessionState.Authenticated(user(2)));
        assertFalse(vm.uiState.getValue().articles.get(0).collect);
        mine.collect = id -> {
            auth.emitSession(new AuthSessionState.Authenticated(user(3)));
            return AppResult.success(Unit.INSTANCE);
        };
        vm.toggleCollect(vm.uiState.getValue().articles.get(0));
        assertFalse(vm.uiState.getValue().articles.get(0).collect);
    }

    @Test public void currentUnauthorizedCollectPromptsLoginButStaleUnauthorizedDoesNot() {
        FakeAuthRepository auth = new FakeAuthRepository(new AuthSessionState.Authenticated(user(1)));
        FakeMineRepository mine = new FakeMineRepository();
        HomeViewModel vm = new HomeViewModel(new FakeContentRepositories.FakeHomeRepository(), mine, auth,
            new RecordArticleVisitUseCase(new FakeHistoryRepository()), PlayHmExecutors.direct());
        List<HomeUiEvent> events = new ArrayList<>();
        vm.events.observe(events::add);
        Article article = vm.uiState.getValue().articles.get(0);
        mine.collect = id -> {
            auth.emitSession(new AuthSessionState.Authenticated(user(2)));
            return AppResult.error(WanError.business(-1001, "not logged in"));
        };
        vm.toggleCollect(article);
        assertTrue(events.isEmpty());
        assertEquals(2L, ((AuthSessionState.Authenticated) auth.getSessionState().getValue()).user.id);

        mine.collect = id -> AppResult.error(WanError.business(-1001, "not logged in"));
        vm.toggleCollect(article);
        assertSame(AuthSessionState.Unauthenticated.INSTANCE, auth.getSessionState().getValue());
        assertEquals(List.of(HomeUiEvent.RequireLogin.INSTANCE), events);
    }

    private static User user(long id) { return new User(id, "user" + id, "User", "", "", 0, 0, 0); }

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

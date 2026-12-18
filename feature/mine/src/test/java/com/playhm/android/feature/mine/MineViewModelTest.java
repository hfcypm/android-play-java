package com.playhm.android.feature.mine;

import static org.junit.Assert.*;
import com.playhm.android.core.common.async.PlayHmExecutors;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.AuthSessionState;
import com.playhm.android.core.domain.usecase.*;
import com.playhm.android.core.model.CollectArticle;
import com.playhm.android.core.model.PageData;
import com.playhm.android.core.model.User;
import java.util.List;
import com.playhm.android.core.testing.*;
import org.junit.Test;

public class MineViewModelTest {
    private final User sampleUser = new User(7L, "playhm", "PlayHM", "", "", 360, 4, 12);

    @Test public void lateFavoritesCannotReplaceNewAccountFavorites() {
        User second = new User(8L, "second", "Second", "", "", 0, 0, 0);
        FakeAuthRepository auth = new FakeAuthRepository(new AuthSessionState.Authenticated(sampleUser));
        FakeMineRepository mine = new FakeMineRepository();
        FakeHistoryRepository history = new FakeHistoryRepository();
        CollectArticle firstFavorite = favorite(1), secondFavorite = favorite(2), lateFavorite = favorite(3);
        mine.collectedArticlesResult = AppResult.success(new PageData<>(List.of(firstFavorite), true, 1));
        MineViewModel vm = new MineViewModel(auth, mine, history, new FakeContentRepositories.FakeSettingsRepository(),
            new AddShareUseCase(mine), new RecordArticleVisitUseCase(history), PlayHmExecutors.direct());
        vm.selectContentTab(MineContentTab.COLLECT);
        assertEquals(List.of(firstFavorite), vm.uiState.getValue().internal.collectItems);

        mine.loadCollectedArticles = page -> {
            auth.emitSession(new AuthSessionState.Authenticated(second));
            assertTrue(vm.uiState.getValue().internal.collectItems.isEmpty());
            mine.loadCollectedArticles = ignored -> AppResult.success(new PageData<>(List.of(secondFavorite), true, 1));
            vm.refreshProfileAndAuthedData();
            return AppResult.success(new PageData<>(List.of(lateFavorite), true, 1));
        };
        vm.refreshProfileAndAuthedData();

        assertEquals(second, ((AuthSessionState.Authenticated) vm.uiState.getValue().session).user);
        assertEquals(MineContentTab.COLLECT, vm.uiState.getValue().internal.activeTab);
        assertEquals(List.of(secondFavorite), vm.uiState.getValue().internal.collectItems);
    }

    private static CollectArticle favorite(int id) {
        return new CollectArticle(id, "Favorite " + id, "", "", "", "", "https://example.com/" + id, id);
    }

    @Test public void coinPanelsMutuallyExclusiveAnd401HidesSection() {
        FakeAuthRepository auth = new FakeAuthRepository(new AuthSessionState.Authenticated(sampleUser));
        FakeMineRepository mine = new FakeMineRepository();
        FakeHistoryRepository hist = new FakeHistoryRepository();
        MineViewModel vm = new MineViewModel(auth, mine, hist, new FakeContentRepositories.FakeSettingsRepository(),
            new AddShareUseCase(mine), new RecordArticleVisitUseCase(hist), PlayHmExecutors.direct());
        assertEquals(CoinPanelMode.NONE, vm.uiState.getValue().internal.coinPanelMode);
        vm.toggleCoinPanel(CoinPanelMode.RECORDS); assertEquals(CoinPanelMode.RECORDS, vm.uiState.getValue().internal.coinPanelMode);
        vm.toggleCoinPanel(CoinPanelMode.RANK); assertEquals(CoinPanelMode.RANK, vm.uiState.getValue().internal.coinPanelMode);
        vm.toggleCoinPanel(CoinPanelMode.RANK); assertEquals(CoinPanelMode.NONE, vm.uiState.getValue().internal.coinPanelMode);
        mine.coinRecordsResult = new AppResult.Error<>(WanError.business(-1001, "未登录"));
        vm.refreshProfileAndAuthedData();
        assertTrue(vm.uiState.getValue().internal.coinHiddenBy401);
        auth.emitSession(new AuthSessionState.Error(WanError.timeout("timeout"), sampleUser));
        assertEquals(sampleUser, ((AuthSessionState.Error) vm.uiState.getValue().session).cachedUser);
        vm.logout();
        assertFalse(vm.uiState.getValue().session instanceof AuthSessionState.Authenticated);
    }
}

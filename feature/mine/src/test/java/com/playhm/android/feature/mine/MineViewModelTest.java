package com.playhm.android.feature.mine;

import static org.junit.Assert.*;
import com.playhm.android.core.common.async.PlayHmExecutors;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.AuthSessionState;
import com.playhm.android.core.domain.usecase.*;
import com.playhm.android.core.model.User;
import com.playhm.android.core.testing.*;
import org.junit.Test;

public class MineViewModelTest {
    private final User sampleUser = new User(7L, "playhm", "PlayHM", "", "", 360, 4, 12);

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

package com.playhm.android.feature.project;

import static org.junit.Assert.*;
import com.playhm.android.core.common.async.Pair;
import com.playhm.android.core.common.async.PlayHmExecutors;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.usecase.RecordArticleVisitUseCase;
import com.playhm.android.core.model.ProjectTab;
import com.playhm.android.core.testing.*;
import java.util.List;
import org.junit.Test;

public class ProjectViewModelTest {
    @Test public void twoLevelRetryAndTabSwitch() {
        FakeContentRepositories.FakeProjectRepository repo = new FakeContentRepositories.FakeProjectRepository();
        repo.tabsResult = new AppResult.Error<>(WanError.network("tabs failed"));
        ProjectViewModel vm = new ProjectViewModel(repo, new RecordArticleVisitUseCase(new FakeHistoryRepository()), PlayHmExecutors.direct());
        assertEquals(-1L, vm.uiState.getValue().selectedCid);
        assertNotNull(vm.uiState.getValue().error);
        repo.tabsResult = new AppResult.Success<>(List.of(new ProjectTab(294L, "完整项目"), new ProjectTab(402L, "跨平台应用")));
        repo.pagesByCid.put(Pair.of(294L, 1), new AppResult.Error<>(WanError.timeout("list timeout")));
        vm.retry();
        assertEquals(294L, vm.uiState.getValue().selectedCid);
        assertNotNull(vm.uiState.getValue().error);
        repo.pagesByCid.remove(Pair.of(294L, 1));
        vm.retry();
        assertNull(vm.uiState.getValue().error);
        assertEquals(1, vm.uiState.getValue().projects.size());
        vm.selectTab(402L);
        assertEquals(402L, vm.uiState.getValue().selectedCid);
        assertEquals("Project-402-1", vm.uiState.getValue().projects.get(0).title);
    }
}

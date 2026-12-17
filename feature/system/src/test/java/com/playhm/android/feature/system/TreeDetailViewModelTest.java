package com.playhm.android.feature.system;

import static org.junit.Assert.*;
import androidx.lifecycle.SavedStateHandle;
import com.playhm.android.core.common.async.PlayHmExecutors;
import com.playhm.android.core.domain.usecase.RecordArticleVisitUseCase;
import com.playhm.android.core.testing.*;
import java.util.Map;
import org.junit.Test;

public class TreeDetailViewModelTest {
    @Test public void cachesArticlesPerSectionCid() {
        FakeContentRepositories.FakeSystemRepository repo = new FakeContentRepositories.FakeSystemRepository();
        SavedStateHandle sh = new SavedStateHandle(Map.of(TreeDetailActivity.EXTRA_CID, 150L, TreeDetailActivity.EXTRA_NAME, "开发环境"));
        TreeDetailViewModel vm = new TreeDetailViewModel(sh, repo, new RecordArticleVisitUseCase(new FakeHistoryRepository()), PlayHmExecutors.direct());
        assertEquals(60L, vm.uiState.getValue().selectedCid);
        assertEquals(1, repo.fetchCalls);
        assertEquals("Sec-60-0", vm.uiState.getValue().articles.get(0).title);
        vm.selectSection(169L);
        assertEquals(2, repo.fetchCalls);
        assertEquals("Sec-169-0", vm.uiState.getValue().articles.get(0).title);
        vm.selectSection(60L);
        assertEquals(2, repo.fetchCalls);
        assertEquals("Sec-60-0", vm.uiState.getValue().articles.get(0).title);
    }
}

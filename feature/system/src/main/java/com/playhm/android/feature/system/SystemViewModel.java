package com.playhm.android.feature.system;

import androidx.lifecycle.ViewModel;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.SystemRepository;
import com.playhm.android.core.model.TreeChapter;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.*;
import javax.inject.Inject;

@HiltViewModel
public class SystemViewModel extends ViewModel {
    private final SystemRepository repo;
    private final PlayHmExecutors executors;
    private final TaskScope scope = new TaskScope();
    private final MutableStateHolder<SystemTreeUiState> _uiState = new MutableStateHolder<>(new SystemTreeUiState(Collections.emptyList(), true, false, null));
    public final StateHolder<SystemTreeUiState> uiState = _uiState;

    @Inject public SystemViewModel(SystemRepository repo, PlayHmExecutors executors) {
        this.repo = repo; this.executors = executors; loadTree(false);
    }

    public void loadTree(boolean force) {
        _uiState.update(s -> new SystemTreeUiState(s.chapters, s.chapters.isEmpty() && !force, force, null));
        scope.submit(executors.io, () -> {
            AppResult<List<TreeChapter>> res = repo.getTreeChapters(force);
            if (res instanceof AppResult.Success<List<TreeChapter>> ok) _uiState.setValue(new SystemTreeUiState(ok.data, false, false, null));
            else if (res instanceof AppResult.Error<List<TreeChapter>> err) _uiState.update(s -> new SystemTreeUiState(s.chapters, false, false, s.chapters.isEmpty() ? err.error : null));
        });
    }
    @Override protected void onCleared() { scope.cancelAll(); super.onCleared(); }
}

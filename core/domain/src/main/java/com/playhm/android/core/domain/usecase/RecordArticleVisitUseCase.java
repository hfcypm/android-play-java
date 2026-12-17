package com.playhm.android.core.domain.usecase;

import androidx.annotation.NonNull;
import com.playhm.android.core.domain.repository.HistoryRepository;
import javax.inject.Inject;

public final class RecordArticleVisitUseCase {
    private final HistoryRepository historyRepository;

    @Inject
    public RecordArticleVisitUseCase(@NonNull HistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    public void invoke(@NonNull String link, @NonNull String title) {
        historyRepository.recordVisit(link, title);
    }
}

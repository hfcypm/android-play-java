package com.playhm.android.core.domain.repository;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.async.StateHolder;
import com.playhm.android.core.model.HistoryEntry;
import java.util.List;

public interface HistoryRepository {
    @NonNull StateHolder<List<HistoryEntry>> getHistoryEntries();
    void recordVisit(@NonNull String link, @NonNull String title);
    void removeVisit(@NonNull String link);
    void clearAllVisits();
}

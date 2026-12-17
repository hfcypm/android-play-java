package com.playhm.android.core.data.repository;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.clock.Clock;
import com.playhm.android.core.common.url.UrlPolicy;
import com.playhm.android.core.database.dao.HistoryDao;
import com.playhm.android.core.database.entity.HistoryEntity;
import com.playhm.android.core.domain.repository.HistoryRepository;
import com.playhm.android.core.model.HistoryEntry;
import java.util.*;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public final class DefaultHistoryRepository implements HistoryRepository {
    public static final int TITLE_MAX_LENGTH = 200;
    private final HistoryDao historyDao;
    private final Clock clock;
    private final MutableStateHolder<List<HistoryEntry>> state = new MutableStateHolder<>(Collections.emptyList());

    @Inject
    public DefaultHistoryRepository(@NonNull HistoryDao historyDao, @NonNull Clock clock, @NonNull PlayHmExecutors executors) {
        this.historyDao = historyDao;
        this.clock = clock;
        executors.io.execute(this::refresh);
    }

    private void refresh() {
        List<HistoryEntity> entities = historyDao.getHistorySnapshot(HistoryDao.HISTORY_LIMIT);
        List<HistoryEntry> out = new ArrayList<>(entities.size());
        for (HistoryEntity e : entities) out.add(e.asExternalModel());
        state.setValue(out);
    }

    @NonNull @Override public StateHolder<List<HistoryEntry>> getHistoryEntries() { return state; }

    @Override
    public void recordVisit(@NonNull String link, @NonNull String title) {
        String norm = UrlPolicy.normalizeHttpLink(link);
        if (norm == null) return;
        String t = title.trim();
        if (t.length() > TITLE_MAX_LENGTH) t = t.substring(0, TITLE_MAX_LENGTH);
        if (t.isEmpty()) {
            String host = UrlPolicy.linkHostname(norm);
            t = host.isEmpty() ? norm : host;
        }
        historyDao.recordVisitAndTrim(new HistoryEntity(norm, t, Math.max(1L, clock.nowMillis())), HistoryDao.HISTORY_LIMIT);
        refresh();
    }

    @Override
    public void removeVisit(@NonNull String link) {
        String norm = UrlPolicy.normalizeHttpLink(link);
        historyDao.deleteByLink(norm != null ? norm : link);
        refresh();
    }

    @Override
    public void clearAllVisits() {
        historyDao.clearAll();
        refresh();
    }
}

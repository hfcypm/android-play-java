package com.playhm.android.core.testing;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.url.UrlPolicy;
import com.playhm.android.core.domain.repository.HistoryRepository;
import com.playhm.android.core.model.HistoryEntry;
import java.util.*;

public final class FakeHistoryRepository implements HistoryRepository {
    private final MutableStateHolder<List<HistoryEntry>> entries = new MutableStateHolder<>(Collections.emptyList());
    @NonNull @Override public StateHolder<List<HistoryEntry>> getHistoryEntries() { return entries; }

    @Override public void recordVisit(@NonNull String link, @NonNull String title) {
        String clean = UrlPolicy.normalizeHttpLink(link);
        if (clean == null) return;
        String t = title.trim().isEmpty() ? clean : title.trim();
        List<HistoryEntry> next = new ArrayList<>();
        next.add(new HistoryEntry(clean, t, System.currentTimeMillis()));
        for (HistoryEntry e : entries.getValue()) if (!e.link.equals(clean) && next.size() < 100) next.add(e);
        entries.setValue(next);
    }

    @Override public void removeVisit(@NonNull String link) {
        String clean = UrlPolicy.normalizeHttpLink(link);
        String target = clean != null ? clean : link;
        List<HistoryEntry> next = new ArrayList<>();
        for (HistoryEntry e : entries.getValue()) if (!e.link.equals(target)) next.add(e);
        entries.setValue(next);
    }

    @Override public void clearAllVisits() { entries.setValue(Collections.emptyList()); }
}

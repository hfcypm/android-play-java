package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import java.util.Objects;

public final class HistoryEntry {
    @NonNull public final String link;
    @NonNull public final String title;
    public final long visitedAt;

    public HistoryEntry(
        @NonNull String link,
        @NonNull String title,
        long visitedAt
    ) {
        this.link = link;
        this.title = title;
        this.visitedAt = visitedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof HistoryEntry that)) return false;
        return Objects.equals(link, that.link) && Objects.equals(title, that.title) && visitedAt == that.visitedAt;
    }

    @Override
    public int hashCode() {
        return Objects.hash(link, title, visitedAt);
    }

    @NonNull
    @Override
    public String toString() {
        return "HistoryEntry(" + "link=" + link + ", " + "title=" + title + ", " + "visitedAt=" + visitedAt + ")";
    }
}

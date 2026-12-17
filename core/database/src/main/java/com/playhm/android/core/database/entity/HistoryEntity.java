package com.playhm.android.core.database.entity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;
import com.playhm.android.core.model.HistoryEntry;
import java.util.Objects;

@Entity(tableName = "browsing_history")
public final class HistoryEntity {
    @PrimaryKey
    @NonNull
    @ColumnInfo(name = "link")
    public final String link;

    @NonNull
    @ColumnInfo(name = "title")
    public final String title;

    @ColumnInfo(name = "visited_at")
    public final long visitedAt;

    public HistoryEntity(@NonNull String link, @NonNull String title, long visitedAt) {
        this.link = link;
        this.title = title;
        this.visitedAt = visitedAt;
    }

    @NonNull
    public HistoryEntry asExternalModel() {
        return new HistoryEntry(link, title, visitedAt);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof HistoryEntity that)) return false;
        return visitedAt == that.visitedAt && Objects.equals(link, that.link)
            && Objects.equals(title, that.title);
    }

    @Override
    public int hashCode() {
        return Objects.hash(link, title, visitedAt);
    }
}

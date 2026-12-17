package com.playhm.android.core.database.dao;

import androidx.annotation.NonNull;
import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Upsert;
import com.playhm.android.core.database.entity.HistoryEntity;
import java.util.List;

@Dao
public abstract class HistoryDao {
    public static final int HISTORY_LIMIT = 100;

    @NonNull
    @Query("SELECT * FROM browsing_history ORDER BY visited_at DESC LIMIT :limit")
    public abstract List<HistoryEntity> getHistorySnapshot(int limit);

    @NonNull
    public List<HistoryEntity> getHistorySnapshot() {
        return getHistorySnapshot(HISTORY_LIMIT);
    }

    @Upsert
    public abstract void upsert(@NonNull HistoryEntity entity);

    @Query("DELETE FROM browsing_history WHERE link = :link")
    public abstract void deleteByLink(@NonNull String link);

    @Query("DELETE FROM browsing_history")
    public abstract void clearAll();

    @Query("DELETE FROM browsing_history WHERE link NOT IN (SELECT link FROM browsing_history ORDER BY visited_at DESC LIMIT :maxEntries)")
    public abstract void trimToLimit(int maxEntries);

    @Transaction
    public void recordVisitAndTrim(@NonNull HistoryEntity entity, int maxEntries) {
        upsert(entity);
        trimToLimit(maxEntries);
    }

    public void recordVisitAndTrim(@NonNull HistoryEntity entity) {
        recordVisitAndTrim(entity, HISTORY_LIMIT);
    }
}

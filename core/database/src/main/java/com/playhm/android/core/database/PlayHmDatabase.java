package com.playhm.android.core.database;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;
import com.playhm.android.core.database.dao.ApiCacheDao;
import com.playhm.android.core.database.dao.HistoryDao;
import com.playhm.android.core.database.dao.WatchlistStockDao;
import com.playhm.android.core.database.entity.ApiCacheEntity;
import com.playhm.android.core.database.entity.HistoryEntity;
import com.playhm.android.core.database.entity.WatchlistStockEntity;

@Database(
    entities = {
        HistoryEntity.class,
        ApiCacheEntity.class,
        WatchlistStockEntity.class
    },
    version = 2,
    exportSchema = false
)
public abstract class PlayHmDatabase extends RoomDatabase {
    public abstract HistoryDao historyDao();
    public abstract ApiCacheDao apiCacheDao();
    public abstract WatchlistStockDao watchlistStockDao();

    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `watchlist_stocks` ("
                    + "`symbol` TEXT NOT NULL, "
                    + "`code` TEXT NOT NULL, "
                    + "`name` TEXT NOT NULL, "
                    + "`board` TEXT NOT NULL, "
                    + "`last_price` REAL, "
                    + "`last_change` REAL, "
                    + "`last_change_percent` REAL, "
                    + "`added_at` INTEGER NOT NULL, "
                    + "PRIMARY KEY(`symbol`))"
            );
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_watchlist_stocks_added_at` "
                    + "ON `watchlist_stocks` (`added_at`)"
            );
        }
    };
}

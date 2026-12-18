package com.playhm.android.core.database;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import com.playhm.android.core.database.dao.ApiCacheDao;
import com.playhm.android.core.database.dao.HistoryDao;
import com.playhm.android.core.database.dao.WatchlistStockDao;
import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.components.SingletonComponent;
import javax.inject.Singleton;

@Module
@InstallIn(SingletonComponent.class)
public final class DatabaseModule {
    @Provides
    @Singleton
    @NonNull
    public static PlayHmDatabase providePlayHmDatabase(@ApplicationContext @NonNull Context context) {
        return databaseBuilder(context, "playhm.db").build();
    }

    static RoomDatabase.Builder<PlayHmDatabase> databaseBuilder(Context context, String name) {
        return Room.databaseBuilder(context, PlayHmDatabase.class, name)
            .addMigrations(PlayHmDatabase.MIGRATION_1_2);
    }

    @Provides
    @NonNull
    public static HistoryDao provideHistoryDao(@NonNull PlayHmDatabase db) {
        return db.historyDao();
    }

    @Provides
    @NonNull
    public static ApiCacheDao provideApiCacheDao(@NonNull PlayHmDatabase db) {
        return db.apiCacheDao();
    }

    @Provides
    @NonNull
    public static WatchlistStockDao provideWatchlistStockDao(@NonNull PlayHmDatabase db) {
        return db.watchlistStockDao();
    }
}

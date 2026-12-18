package com.playhm.android.core.database;

import static org.junit.Assert.*;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.playhm.android.core.database.entity.HistoryEntity;
import com.playhm.android.core.database.entity.WatchlistStockEntity;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class PlayHmDatabaseMigrationTest {
    private static final String NAME = "room-migration-test.db";
    private static final String LINK = "https://example.com/history";
    private Context context;

    @Before public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        context.deleteDatabase(NAME);
    }

    @After public void tearDown() { context.deleteDatabase(NAME); }

    @Test public void upgradesHistoricalV1AndKeepsExistingRows() {
        createHistoricalV1(1);
        PlayHmDatabase db = DatabaseModule.databaseBuilder(context, NAME).build();
        try {
            assertEquals(2, db.getOpenHelper().getWritableDatabase().getVersion());
            HistoryEntity history = db.historyDao().getHistorySnapshot().get(0);
            assertEquals(LINK, history.link);
            assertEquals("v1 history", history.title);
            assertEquals(123L, history.visitedAt);
            assertEquals("{}", db.apiCacheDao().getByKey("v1-cache").payloadJson);
            assertEquals(0, db.watchlistStockDao().getCount());
            db.watchlistStockDao().upsert(stock());
        } finally {
            db.close();
        }
        PlayHmDatabase reopened = DatabaseModule.databaseBuilder(context, NAME).build();
        try {
            assertEquals(stock(), reopened.watchlistStockDao().getBySymbol(stock().symbol));
            assertEquals(LINK, reopened.historyDao().getHistorySnapshot().get(0).link);
        } finally {
            reopened.close();
        }
    }

    @Test public void missingMigrationFailsClosedWithoutDeletingData() {
        createHistoricalV1(99);
        PlayHmDatabase room = DatabaseModule.databaseBuilder(context, NAME).build();
        try {
            assertThrows(IllegalStateException.class, () -> room.getOpenHelper().getWritableDatabase());
        } finally {
            room.close();
        }
        try (SQLiteDatabase db = SQLiteDatabase.openDatabase(context.getDatabasePath(NAME).getPath(), null,
                SQLiteDatabase.OPEN_READONLY);
             android.database.Cursor rows = db.rawQuery("SELECT link FROM browsing_history", null)) {
            assertEquals(99, db.getVersion());
            assertTrue(rows.moveToFirst());
            assertEquals(LINK, rows.getString(0));
        }
    }

    private void createHistoricalV1(int userVersion) {
        // DDL reconstructed from Kotlin upstream commit 08a7babe, before the watchlist table existed.
        try (SQLiteDatabase db = context.openOrCreateDatabase(NAME, Context.MODE_PRIVATE, null)) {
            db.execSQL("CREATE TABLE browsing_history (link TEXT NOT NULL, title TEXT NOT NULL, visited_at INTEGER NOT NULL, PRIMARY KEY(link))");
            db.execSQL("CREATE TABLE api_cache (cache_key TEXT NOT NULL, tag TEXT NOT NULL, payload_json TEXT NOT NULL, updated_at INTEGER NOT NULL, ttl_millis INTEGER NOT NULL, PRIMARY KEY(cache_key))");
            db.execSQL("INSERT INTO browsing_history VALUES (?, ?, ?)", new Object[] { LINK, "v1 history", 123L });
            db.execSQL("INSERT INTO api_cache VALUES ('v1-cache', 'public', '{}', 123, 456)");
            db.setVersion(userVersion);
        }
    }

    private static WatchlistStockEntity stock() {
        return new WatchlistStockEntity("sh600000", "600000", "Stock", "SH_MAIN", 10d, null, null, 456L);
    }
}

package com.playhm.android.core.database.dao;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;
import com.playhm.android.core.database.entity.WatchlistStockEntity;
import java.util.List;

@Dao
public interface WatchlistStockDao {
    @NonNull
    @Query("SELECT symbol FROM watchlist_stocks ORDER BY added_at DESC")
    List<String> getWatchlistSymbols();

    @Query("SELECT COUNT(*) FROM watchlist_stocks")
    int getCount();

    @Query("SELECT EXISTS(SELECT 1 FROM watchlist_stocks WHERE symbol = :symbol)")
    boolean isInWatchlist(@NonNull String symbol);

    @NonNull
    @Query("SELECT * FROM watchlist_stocks ORDER BY added_at DESC LIMIT :limit OFFSET :offset")
    List<WatchlistStockEntity> getWatchlistPage(int limit, int offset);

    @Nullable
    @Query("SELECT * FROM watchlist_stocks WHERE symbol = :symbol LIMIT 1")
    WatchlistStockEntity getBySymbol(@NonNull String symbol);

    @Upsert
    void upsert(@NonNull WatchlistStockEntity entity);

    @Upsert
    void upsertAll(@NonNull List<WatchlistStockEntity> entities);

    @Query("UPDATE watchlist_stocks SET name = CASE WHEN :name != '' THEN :name ELSE name END, board = :board, last_price = :price, last_change = :change, last_change_percent = :changePercent WHERE symbol = :symbol")
    void updateQuoteSnapshot(
        @NonNull String symbol,
        @NonNull String name,
        @NonNull String board,
        double price,
        double change,
        double changePercent
    );

    @Query("DELETE FROM watchlist_stocks WHERE symbol = :symbol")
    void deleteBySymbol(@NonNull String symbol);
}

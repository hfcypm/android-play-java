package com.playhm.android.core.database.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import com.playhm.android.core.model.StockMarketBoard;
import com.playhm.android.core.model.WatchlistStockItem;
import java.util.Objects;

@Entity(
    tableName = "watchlist_stocks",
    indices = { @Index(value = { "added_at" }) }
)
public final class WatchlistStockEntity {
    @PrimaryKey
    @NonNull
    @ColumnInfo(name = "symbol")
    public final String symbol;

    @NonNull
    @ColumnInfo(name = "code")
    public final String code;

    @NonNull
    @ColumnInfo(name = "name")
    public final String name;

    @NonNull
    @ColumnInfo(name = "board")
    public final String board;

    @Nullable
    @ColumnInfo(name = "last_price")
    public final Double lastPrice;

    @Nullable
    @ColumnInfo(name = "last_change")
    public final Double lastChange;

    @Nullable
    @ColumnInfo(name = "last_change_percent")
    public final Double lastChangePercent;

    @ColumnInfo(name = "added_at")
    public final long addedAt;

    public WatchlistStockEntity(
        @NonNull String symbol,
        @NonNull String code,
        @NonNull String name,
        @NonNull String board,
        @Nullable Double lastPrice,
        @Nullable Double lastChange,
        @Nullable Double lastChangePercent,
        long addedAt
    ) {
        this.symbol = symbol;
        this.code = code;
        this.name = name;
        this.board = board;
        this.lastPrice = lastPrice;
        this.lastChange = lastChange;
        this.lastChangePercent = lastChangePercent;
        this.addedAt = addedAt;
    }

    @NonNull
    public WatchlistStockItem asExternalModel() {
        return new WatchlistStockItem(
            symbol, code, name, StockMarketBoard.fromNameOrDefault(board),
            lastPrice, lastChange, lastChangePercent, addedAt
        );
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof WatchlistStockEntity that)) return false;
        return addedAt == that.addedAt && Objects.equals(symbol, that.symbol)
            && Objects.equals(code, that.code) && Objects.equals(name, that.name)
            && Objects.equals(board, that.board) && Objects.equals(lastPrice, that.lastPrice)
            && Objects.equals(lastChange, that.lastChange)
            && Objects.equals(lastChangePercent, that.lastChangePercent);
    }

    @Override
    public int hashCode() {
        return Objects.hash(symbol, code, name, board, lastPrice, lastChange, lastChangePercent, addedAt);
    }
}

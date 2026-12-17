package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.Locale;
import java.util.Objects;

public final class WatchlistStockItem {
    @NonNull public final String symbol;
    @NonNull public final String code;
    @NonNull public final String name;
    @NonNull public final StockMarketBoard board;
    @Nullable public final Double price;
    @Nullable public final Double change;
    @Nullable public final Double changePercent;
    public final long addedAt;

    public WatchlistStockItem(
        @NonNull String symbol,
        @NonNull String code,
        @NonNull String name,
        @NonNull StockMarketBoard board,
        @Nullable Double price,
        @Nullable Double change,
        @Nullable Double changePercent,
        long addedAt
    ) {
        this.symbol = symbol;
        this.code = code;
        this.name = name;
        this.board = board;
        this.price = price;
        this.change = change;
        this.changePercent = changePercent;
        this.addedAt = addedAt;
    }

    public static final int PAGE_SIZE = 30;
    @NonNull public String getDisplayCode() {
        String p = symbol.length() >= 2 ? symbol.substring(0, 2) : symbol;
        return p.toUpperCase(Locale.ROOT) + "." + code;
    }
    @NonNull public WatchlistStockItem withQuote(@Nullable String name, @Nullable StockMarketBoard board,
                                                 @Nullable Double price, @Nullable Double change, @Nullable Double changePercent) {
        String n = (name != null && !name.isEmpty()) ? name : this.name;
        StockMarketBoard b = board != null ? board : this.board;
        return new WatchlistStockItem(symbol, code, n, b, price, change, changePercent, addedAt);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof WatchlistStockItem that)) return false;
        return Objects.equals(symbol, that.symbol) && Objects.equals(code, that.code) && Objects.equals(name, that.name) && Objects.equals(board, that.board) && Objects.equals(price, that.price) && Objects.equals(change, that.change) && Objects.equals(changePercent, that.changePercent) && addedAt == that.addedAt;
    }

    @Override
    public int hashCode() {
        return Objects.hash(symbol, code, name, board, price, change, changePercent, addedAt);
    }

    @NonNull
    @Override
    public String toString() {
        return "WatchlistStockItem(" + "symbol=" + symbol + ", " + "code=" + code + ", " + "name=" + name + ", " + "board=" + board + ", " + "price=" + price + ", " + "change=" + change + ", " + "changePercent=" + changePercent + ", " + "addedAt=" + addedAt + ")";
    }
}

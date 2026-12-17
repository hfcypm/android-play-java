package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.Locale;
import java.util.Objects;

public final class StockSearchCandidate {
    @NonNull public final String symbol;
    @NonNull public final String code;
    @NonNull public final String name;
    @NonNull public final String pinyin;
    @NonNull public final StockMarketBoard board;
    @Nullable public final Double price;
    @Nullable public final Double change;
    @Nullable public final Double changePercent;

    public StockSearchCandidate(
        @NonNull String symbol,
        @NonNull String code,
        @NonNull String name,
        @NonNull String pinyin,
        @NonNull StockMarketBoard board
    ) {
        this(symbol, code, name, pinyin, board, null, null, null);
    }

    public StockSearchCandidate(
        @NonNull String symbol,
        @NonNull String code,
        @NonNull String name,
        @NonNull String pinyin,
        @NonNull StockMarketBoard board,
        @Nullable Double price,
        @Nullable Double change,
        @Nullable Double changePercent
    ) {
        this.symbol = symbol;
        this.code = code;
        this.name = name;
        this.pinyin = pinyin;
        this.board = board;
        this.price = price;
        this.change = change;
        this.changePercent = changePercent;
    }

    @NonNull public String getDisplayCode() {
        String p = symbol.length() >= 2 ? symbol.substring(0, 2) : symbol;
        return p.toUpperCase(Locale.ROOT) + "." + code;
    }
    @NonNull public StockSearchCandidate withQuote(@Nullable Double price, @Nullable Double change, @Nullable Double changePercent) {
        return new StockSearchCandidate(symbol, code, name, pinyin, board, price, change, changePercent);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StockSearchCandidate that)) return false;
        return Objects.equals(symbol, that.symbol) && Objects.equals(code, that.code) && Objects.equals(name, that.name) && Objects.equals(pinyin, that.pinyin) && Objects.equals(board, that.board) && Objects.equals(price, that.price) && Objects.equals(change, that.change) && Objects.equals(changePercent, that.changePercent);
    }

    @Override
    public int hashCode() {
        return Objects.hash(symbol, code, name, pinyin, board, price, change, changePercent);
    }

    @NonNull
    @Override
    public String toString() {
        return "StockSearchCandidate(" + "symbol=" + symbol + ", " + "code=" + code + ", " + "name=" + name + ", " + "pinyin=" + pinyin + ", " + "board=" + board + ", " + "price=" + price + ", " + "change=" + change + ", " + "changePercent=" + changePercent + ")";
    }
}

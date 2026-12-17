package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class StockQuoteDetail {
    @NonNull public final String symbol;
    @NonNull public final String code;
    @NonNull public final String name;
    @NonNull public final StockMarketBoard board;
    public final double price;
    public final double prevClose;
    public final double open;
    public final double high;
    public final double low;
    public final double change;
    public final double changePercent;
    public final long volumeHands;
    public final double amountYuan;
    @Nullable public final Double turnoverRate;
    @Nullable public final Double amplitude;
    @Nullable public final Double volumeRatio;
    @Nullable public final Double peTtm;
    @Nullable public final Double pb;
    @Nullable public final Double totalMarketCapYi;
    @Nullable public final Double floatMarketCapYi;
    @Nullable public final Double limitUp;
    @Nullable public final Double limitDown;
    public final long outerVolumeHands;
    public final long innerVolumeHands;
    @NonNull public final List<StockBookLevel> bidLevels;
    @NonNull public final List<StockBookLevel> askLevels;
    @NonNull public final String updateTime;
    @NonNull public final String source;
    public final boolean isIndex;

    public StockQuoteDetail(
        @NonNull String symbol,
        @NonNull String code,
        @NonNull String name,
        @NonNull StockMarketBoard board,
        double price,
        double prevClose,
        double open,
        double high,
        double low,
        double change,
        double changePercent,
        long volumeHands,
        double amountYuan,
        @Nullable Double turnoverRate,
        @Nullable Double amplitude,
        @Nullable Double volumeRatio,
        @Nullable Double peTtm,
        @Nullable Double pb,
        @Nullable Double totalMarketCapYi,
        @Nullable Double floatMarketCapYi,
        @Nullable Double limitUp,
        @Nullable Double limitDown,
        long outerVolumeHands,
        long innerVolumeHands,
        @NonNull List<StockBookLevel> bidLevels,
        @NonNull List<StockBookLevel> askLevels,
        @NonNull String updateTime,
        @NonNull String source,
        boolean isIndex
    ) {
        this.symbol = symbol;
        this.code = code;
        this.name = name;
        this.board = board;
        this.price = price;
        this.prevClose = prevClose;
        this.open = open;
        this.high = high;
        this.low = low;
        this.change = change;
        this.changePercent = changePercent;
        this.volumeHands = volumeHands;
        this.amountYuan = amountYuan;
        this.turnoverRate = turnoverRate;
        this.amplitude = amplitude;
        this.volumeRatio = volumeRatio;
        this.peTtm = peTtm;
        this.pb = pb;
        this.totalMarketCapYi = totalMarketCapYi;
        this.floatMarketCapYi = floatMarketCapYi;
        this.limitUp = limitUp;
        this.limitDown = limitDown;
        this.outerVolumeHands = outerVolumeHands;
        this.innerVolumeHands = innerVolumeHands;
        this.bidLevels = bidLevels;
        this.askLevels = askLevels;
        this.updateTime = updateTime;
        this.source = source;
        this.isIndex = isIndex;
    }

    @NonNull public String getDisplayCode() {
        String p = symbol.length() >= 2 ? symbol.substring(0, 2) : symbol;
        return p.toUpperCase(Locale.ROOT) + "." + code;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StockQuoteDetail that)) return false;
        return Objects.equals(symbol, that.symbol) && Objects.equals(code, that.code) && Objects.equals(name, that.name) && Objects.equals(board, that.board) && Double.compare(that.price, price) == 0 && Double.compare(that.prevClose, prevClose) == 0 && Double.compare(that.open, open) == 0 && Double.compare(that.high, high) == 0 && Double.compare(that.low, low) == 0 && Double.compare(that.change, change) == 0 && Double.compare(that.changePercent, changePercent) == 0 && volumeHands == that.volumeHands && Double.compare(that.amountYuan, amountYuan) == 0 && Objects.equals(turnoverRate, that.turnoverRate) && Objects.equals(amplitude, that.amplitude) && Objects.equals(volumeRatio, that.volumeRatio) && Objects.equals(peTtm, that.peTtm) && Objects.equals(pb, that.pb) && Objects.equals(totalMarketCapYi, that.totalMarketCapYi) && Objects.equals(floatMarketCapYi, that.floatMarketCapYi) && Objects.equals(limitUp, that.limitUp) && Objects.equals(limitDown, that.limitDown) && outerVolumeHands == that.outerVolumeHands && innerVolumeHands == that.innerVolumeHands && Objects.equals(bidLevels, that.bidLevels) && Objects.equals(askLevels, that.askLevels) && Objects.equals(updateTime, that.updateTime) && Objects.equals(source, that.source) && isIndex == that.isIndex;
    }

    @Override
    public int hashCode() {
        return Objects.hash(symbol, code, name, board, price, prevClose, open, high, low, change, changePercent, volumeHands, amountYuan, turnoverRate, amplitude, volumeRatio, peTtm, pb, totalMarketCapYi, floatMarketCapYi, limitUp, limitDown, outerVolumeHands, innerVolumeHands, bidLevels, askLevels, updateTime, source, isIndex);
    }

    @NonNull
    @Override
    public String toString() {
        return "StockQuoteDetail(" + "symbol=" + symbol + ", " + "code=" + code + ", " + "name=" + name + ", " + "board=" + board + ", " + "price=" + price + ", " + "prevClose=" + prevClose + ", " + "open=" + open + ", " + "high=" + high + ", " + "low=" + low + ", " + "change=" + change + ", " + "changePercent=" + changePercent + ", " + "volumeHands=" + volumeHands + ", " + "amountYuan=" + amountYuan + ", " + "turnoverRate=" + turnoverRate + ", " + "amplitude=" + amplitude + ", " + "volumeRatio=" + volumeRatio + ", " + "peTtm=" + peTtm + ", " + "pb=" + pb + ", " + "totalMarketCapYi=" + totalMarketCapYi + ", " + "floatMarketCapYi=" + floatMarketCapYi + ", " + "limitUp=" + limitUp + ", " + "limitDown=" + limitDown + ", " + "outerVolumeHands=" + outerVolumeHands + ", " + "innerVolumeHands=" + innerVolumeHands + ", " + "bidLevels=" + bidLevels + ", " + "askLevels=" + askLevels + ", " + "updateTime=" + updateTime + ", " + "source=" + source + ", " + "isIndex=" + isIndex + ")";
    }
}

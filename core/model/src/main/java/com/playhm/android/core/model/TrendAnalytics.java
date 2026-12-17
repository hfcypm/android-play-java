package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.clock.PlayHmTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TrendAnalytics {
    public static final int DEFAULT_TREND_DAYS = 7;
    private TrendAnalytics() { }

    @NonNull public static List<TrendBarPoint> buildCoinTrend(@NonNull List<CoinRecord> records, long anchorMs) {
        return buildCoinTrend(records, anchorMs, DEFAULT_TREND_DAYS);
    }

    @NonNull public static List<TrendBarPoint> buildCoinTrend(@NonNull List<CoinRecord> records, long anchorMs, int days) {
        Map<String, Integer> totals = new HashMap<>();
        for (CoinRecord record : records) {
            if (record.date <= 0L) continue;
            String key = PlayHmTime.formatDayKey(record.date);
            totals.put(key, totals.getOrDefault(key, 0) + record.coinCount);
        }
        List<PlayHmTime.DaySlot> slots = PlayHmTime.daySlots(anchorMs, days);
        List<TrendBarPoint> out = new ArrayList<>(slots.size());
        for (PlayHmTime.DaySlot slot : slots) {
            out.add(new TrendBarPoint(slot.key, slot.label, totals.getOrDefault(slot.key, 0)));
        }
        return out;
    }

    @NonNull public static List<TrendBarPoint> buildReadTrend(@NonNull List<HistoryEntry> entries, long anchorMs) {
        return buildReadTrend(entries, anchorMs, DEFAULT_TREND_DAYS);
    }

    @NonNull public static List<TrendBarPoint> buildReadTrend(@NonNull List<HistoryEntry> entries, long anchorMs, int days) {
        Map<String, Integer> counts = new HashMap<>();
        for (HistoryEntry entry : entries) {
            if (entry.visitedAt <= 0L) continue;
            String key = PlayHmTime.formatDayKey(entry.visitedAt);
            counts.put(key, counts.getOrDefault(key, 0) + 1);
        }
        List<PlayHmTime.DaySlot> slots = PlayHmTime.daySlots(anchorMs, days);
        List<TrendBarPoint> out = new ArrayList<>(slots.size());
        for (PlayHmTime.DaySlot slot : slots) {
            out.add(new TrendBarPoint(slot.key, slot.label, counts.getOrDefault(slot.key, 0)));
        }
        return out;
    }

    public static int sumTrend(@NonNull List<TrendBarPoint> points) {
        int sum = 0;
        for (TrendBarPoint p : points) sum += p.value;
        return sum;
    }

    @NonNull public static String signedCoin(int value) {
        if (value == 0) return "0";
        return value > 0 ? "+" + value : Integer.toString(value);
    }
}

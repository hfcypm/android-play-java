package com.playhm.android.core.model;

import static org.junit.Assert.assertEquals;
import java.util.List;
import org.junit.Test;

public class TrendAnalyticsTest {
    private static final long ANCHOR_MS = 1_796_443_200_000L;
    private static final long DAY_MS = 86_400_000L;

    @Test
    public void buildReadTrendBucketsVisitsByAsiaShanghaiDateAndSums7d() {
        List<HistoryEntry> entries = List.of(
            new HistoryEntry("https://a.com/1", "A1", ANCHOR_MS - 1_000L),
            new HistoryEntry("https://a.com/2", "A2", ANCHOR_MS - 30_000L),
            new HistoryEntry("https://a.com/3", "A3", ANCHOR_MS - 2 * DAY_MS),
            new HistoryEntry("https://a.com/old", "Old", ANCHOR_MS - 10 * DAY_MS)
        );
        List<TrendBarPoint> points = TrendAnalytics.buildReadTrend(entries, ANCHOR_MS, 7);
        assertEquals(7, points.size());
        assertEquals(2, points.get(points.size() - 1).value);
        assertEquals(3, TrendAnalytics.sumTrend(points));
        assertEquals("2026-12-05", points.get(points.size() - 1).key);
    }

    @Test
    public void buildCoinTrendSumsCoinDeltasPerShanghaiDay() {
        List<CoinRecord> records = List.of(
            new CoinRecord(1L, 15, ANCHOR_MS, "", "Sign in"),
            new CoinRecord(2L, 10, ANCHOR_MS - 3_600_000L, "", "Article"),
            new CoinRecord(3L, 20, ANCHOR_MS - DAY_MS, "", "Yesterday")
        );
        List<TrendBarPoint> buckets = TrendAnalytics.buildCoinTrend(records, ANCHOR_MS, 7);
        assertEquals(7, buckets.size());
        assertEquals(25, buckets.get(buckets.size() - 1).value);
        assertEquals(20, buckets.get(buckets.size() - 2).value);
        assertEquals("+45", TrendAnalytics.signedCoin(TrendAnalytics.sumTrend(buckets)));
    }

    @Test
    public void appSkinResolveFallsBackToNoneOnUnknownKey() {
        assertEquals(AppSkin.SPRING_FESTIVAL, AppSkin.resolve("spring-festival"));
        assertEquals(AppSkin.NONE, AppSkin.resolve("unknown-skin"));
        assertEquals(AppSkin.NONE, AppSkin.resolve(null));
    }
}

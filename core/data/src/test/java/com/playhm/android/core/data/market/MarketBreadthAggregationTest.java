package com.playhm.android.core.data.market;

import static org.junit.Assert.*;
import com.playhm.android.core.data.repository.DefaultMarketRepository;
import com.playhm.android.core.model.market.MarketBreadth;
import com.playhm.android.core.model.market.QuoteRow;
import java.util.*;
import org.junit.Test;

public class MarketBreadthAggregationTest {
    private static QuoteRow row(String code, Double pct, Double price) {
        return new QuoteRow("0." + code, code, "测试" + code, price, pct,
            null, null, null, null, null, null, null, null, Collections.emptyList());
    }

    @Test
    public void aggregateCountsUpDownFlatBuckets() {
        List<QuoteRow> rows = List.of(
            row("000001", 10.0, 10.0), row("000002", 3.4, 10.0), row("000003", 0.2, 10.0),
            row("000004", 0.0, 10.0), row("000005", -2.6, 10.0), row("000006", -10.0, 10.0),
            row("000007", null, null)
        );
        MarketBreadth b = DefaultMarketRepository.aggregateBreadth(rows, 10);
        assertEquals(3, b.upCount);
        assertEquals(2, b.downCount);
        assertEquals(1, b.flatCount);
        assertEquals(1, b.limitUpCount);
        assertEquals(1, b.limitDownCount);
        assertEquals(6, b.getTotalCount());
        assertTrue(b.local);
        assertEquals(21, b.buckets.size());
    }

    @Test
    public void aggregateUses20And30PercentRanges() {
        List<QuoteRow> rows = List.of(row("300750", 20.0, 10.0), row("830799", 30.0, 10.0));
        assertEquals(41, DefaultMarketRepository.aggregateBreadth(rows, 20).buckets.size());
        assertEquals(61, DefaultMarketRepository.aggregateBreadth(rows, 30).buckets.size());
        assertEquals(1, DefaultMarketRepository.aggregateBreadth(rows, 20).limitUpCount);
        assertEquals(1, DefaultMarketRepository.aggregateBreadth(rows, 30).limitUpCount);
    }

    @Test
    public void bucketOfRoundsAndClamps() {
        assertEquals(3, DefaultMarketRepository.bucketOf(3.4));
        assertEquals(4, DefaultMarketRepository.bucketOf(3.6));
        assertEquals(-3, DefaultMarketRepository.bucketOf(-3.4));
        assertEquals(-30, DefaultMarketRepository.bucketOf(-99.0));
        assertEquals(30, DefaultMarketRepository.bucketOf(99.0));
    }

    @Test
    public void emptyListZeroBreadth() {
        MarketBreadth b = DefaultMarketRepository.aggregateBreadth(Collections.emptyList(), 10);
        assertEquals(0, b.getTotalCount());
        assertEquals(0.0, b.getUpRatioPct(), 1e-9);
    }
}

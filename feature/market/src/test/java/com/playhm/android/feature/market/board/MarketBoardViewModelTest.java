package com.playhm.android.feature.market.board;

import static org.junit.Assert.*;
import androidx.lifecycle.SavedStateHandle;
import com.playhm.android.core.common.async.PlayHmExecutors;
import com.playhm.android.core.model.market.*;
import com.playhm.android.core.testing.FakeMarketRepository;
import com.playhm.android.feature.market.MarketExtras;
import java.util.*;
import org.junit.Test;

public class MarketBoardViewModelTest {
    private MarketBoardViewModel vm(MarketModule m, FakeMarketRepository r) {
        return new MarketBoardViewModel(r, new SavedStateHandle(Map.of(MarketExtras.EXTRA_MODULE_KEY, m.key)), PlayHmExecutors.direct());
    }
    @Test public void csiHasThreeSegmentsAndIndependentCursors() {
        FakeMarketRepository r = new FakeMarketRepository(240, () -> false);
        MarketBoardViewModel v = vm(MarketModule.CSI_ALL, r);
        assertEquals(List.of(BoardSegment.SH, BoardSegment.SZ, BoardSegment.BJ), v.segments);
        assertTrue(v.hasSegments());
        assertFalse(vm(MarketModule.BSE, r).hasSegments());
        v.loadMoreSegment(BoardSegment.SH);
        assertEquals(2, v.segmentState(BoardSegment.SH).getValue().page);
        assertEquals(200, v.segmentState(BoardSegment.SH).getValue().rows.size());
        assertEquals(1, v.segmentState(BoardSegment.SZ).getValue().page);
        v.setSegmentSort(BoardSegment.SZ, MarketSort.AMOUNT);
        assertEquals(MarketSort.AMOUNT, v.segmentState(BoardSegment.SZ).getValue().sort);
        assertEquals(MarketSort.CHANGE, v.segmentState(BoardSegment.SH).getValue().sort);
        v.setSegmentSort(BoardSegment.SH, MarketSort.CHANGE);
        assertFalse(v.segmentState(BoardSegment.SH).getValue().desc);
    }
    @Test public void paginationStopsAtTotal() {
        FakeMarketRepository r = new FakeMarketRepository(150, () -> false);
        MarketBoardViewModel v = vm(MarketModule.CSI_ALL, r);
        v.loadMoreSegment(BoardSegment.SH);
        assertEquals(150, v.segmentState(BoardSegment.SH).getValue().rows.size());
        assertFalse(v.segmentState(BoardSegment.SH).getValue().hasMore);
        int before = r.listCalls; v.loadMoreSegment(BoardSegment.SH); assertEquals(before, r.listCalls);
    }
}

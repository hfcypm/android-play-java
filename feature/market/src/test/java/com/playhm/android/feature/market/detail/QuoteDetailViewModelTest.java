package com.playhm.android.feature.market.detail;

import static org.junit.Assert.*;
import androidx.lifecycle.SavedStateHandle;
import com.playhm.android.core.common.async.PlayHmExecutors;
import com.playhm.android.core.model.market.*;
import com.playhm.android.core.testing.FakeMarketRepository;
import com.playhm.android.feature.market.MarketExtras;
import java.util.*;
import org.junit.Test;

public class QuoteDetailViewModelTest {
    private QuoteDetailViewModel vm(String secId) {
        return new QuoteDetailViewModel(new FakeMarketRepository(),
            new SavedStateHandle(Map.of(MarketExtras.EXTRA_SEC_ID, secId, MarketExtras.EXTRA_SEC_NAME, "贵州茅台")), PlayHmExecutors.direct());
    }
    @Test public void startsWithMinuteAndLazyLoadsDepth() {
        QuoteDetailViewModel v = vm("1.600519");
        assertEquals(ChartMode.MINUTE, v.uiState.getValue().chartMode);
        assertNotNull(v.uiState.getValue().snapshot); assertNotNull(v.uiState.getValue().minute);
        assertTrue(v.uiState.getValue().loadedTabs.isEmpty());
        v.selectPeriod(KPeriod.WEEK); assertEquals(KPeriod.WEEK, v.uiState.getValue().candles.period);
        v.selectAdjust(Adjust.NONE); assertEquals(Adjust.NONE, v.uiState.getValue().candles.adjust);
        v.selectTab(DetailTab.TICKS); assertFalse(v.uiState.getValue().ticks.isEmpty());
        long ts = v.uiState.getValue().lastTickRefreshAtMillis;
        v.selectTab(DetailTab.FUND_FLOW); v.selectTab(DetailTab.TICKS);
        assertEquals(ts, v.uiState.getValue().lastTickRefreshAtMillis);
        v.selectTab(DetailTab.ORDER_BOOK); assertEquals(5, v.uiState.getValue().orderBook.asks.size());
        v.selectTab(DetailTab.DEPTH); assertFalse(v.uiState.getValue().billboards.isEmpty());
        v.selectTab(DetailTab.MARGIN); assertNotNull(v.uiState.getValue().margin);
        v.selectChartMode(ChartMode.MINUTE_5D); assertEquals(5, v.uiState.getValue().minute.days);
    }
    @Test public void boardHidesStockOnlyTabs() {
        QuoteDetailViewModel v = vm("90.BK1036");
        assertTrue(v.uiState.getValue().isBoard);
        assertEquals(List.of(DetailTab.CHART, DetailTab.FUND_FLOW), v.getAvailableTabs());
    }
}

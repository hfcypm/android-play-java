package com.playhm.android.core.data.market;

import static org.junit.Assert.*;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.error.WanErrorKind;
import com.playhm.android.core.common.result.AppResult;
import org.junit.Before;
import org.junit.Test;

public class MarketSourceRouterTest {
    private MarketSourceRouter router;
    @Before public void setUp() { router = new MarketSourceRouter(); }

    @Test public void primarySuccessDoesNotTouchFallback() {
        int[] fb = { 0 };
        AppResult<SourceCall<String>> r = router.route(MarketCapability.QUOTE_LIST, () -> "em", () -> { fb[0]++; return "tx"; });
        assertEquals("em", ((AppResult.Success<SourceCall<String>>) r).data.value);
        assertEquals(0, fb[0]);
    }

    @Test public void networkFailureFallsBack() {
        AppResult<SourceCall<String>> r = router.route(MarketCapability.QUOTE_SNAPSHOT,
            () -> { throw WanError.network("boom"); }, () -> "tx");
        assertEquals("tx", ((AppResult.Success<SourceCall<String>>) r).data.value);
        assertEquals(MarketSourceName.TENCENT, ((AppResult.Success<SourceCall<String>>) r).data.source);
    }

    @Test public void clientErrorDoesNotFallBack() {
        int[] fb = { 0 };
        AppResult<SourceCall<String>> r = router.route(MarketCapability.QUOTE_LIST,
            () -> { throw WanError.fromStatus(403); }, () -> { fb[0]++; return "tx"; });
        assertTrue(r instanceof AppResult.Error);
        assertEquals(0, fb[0]);
    }

    @Test public void parseFailureFallsBack() {
        AppResult<SourceCall<String>> r = router.route(MarketCapability.MINUTE,
            () -> { throw WanError.parse("bad"); }, () -> "tx-minute");
        assertEquals("tx-minute", ((AppResult.Success<SourceCall<String>>) r).data.value);
    }

    @Test public void threeFailuresCoolDownAndExpire() {
        long[] now = { 1_000_000L };
        for (int i = 0; i < MarketSourceRouter.FAILURE_THRESHOLD; i++) {
            router.route(MarketCapability.FUND_FLOW, () -> { throw WanError.network("down"); }, null, () -> now[0]);
        }
        MarketSourceRouter.CapabilityHealth h = router.diagnosticsSnapshot(now[0]).stream()
            .filter(x -> x.capability == MarketCapability.FUND_FLOW).findFirst().orElseThrow();
        assertTrue(h.coolingDown);
        int[] primaryCalls = { 0 };
        AppResult<SourceCall<String>> r = router.route(MarketCapability.FUND_FLOW,
            () -> { primaryCalls[0]++; return "em"; }, () -> "tx", () -> now[0]);
        assertEquals("tx", ((AppResult.Success<SourceCall<String>>) r).data.value);
        assertEquals(0, primaryCalls[0]);

        now[0] += MarketSourceRouter.COOLDOWN_MS + 1;
        AppResult<SourceCall<String>> r2 = router.route(MarketCapability.FUND_FLOW, () -> "em", null, () -> now[0]);
        assertEquals("em", ((AppResult.Success<SourceCall<String>>) r2).data.value);
    }

    @Test public void noFallbackPropagatesTimeout() {
        AppResult<SourceCall<String>> r = router.route(MarketCapability.KLINE, () -> { throw WanError.timeout(); }, null);
        assertEquals(WanErrorKind.TIMEOUT, ((AppResult.Error) r).error.kind);
    }
}

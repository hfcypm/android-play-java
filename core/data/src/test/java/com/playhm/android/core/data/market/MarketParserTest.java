package com.playhm.android.core.data.market;

import static com.google.common.truth.Truth.assertThat;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.error.WanErrorKind;
import com.playhm.android.core.data.market.source.MarketParsers;
import com.playhm.android.core.data.market.source.TencentSource;
import com.playhm.android.core.model.market.*;
import java.time.ZonedDateTime;
import java.util.*;
import org.junit.Test;

public class MarketParserTest {
    private static JsonObject obj(String json) { return JsonParser.parseString(json).getAsJsonObject(); }

    @Test public void lenientPrimitivesAndDiffShapes() {
        JsonObject e = obj("{\"a\":12.34,\"b\":\"-\",\"c\":null,\"d\":\"\",\"e\":\"5.6\",\"f\":7}");
        assertThat(MarketJson.asDoubleOrNull(e.get("a"))).isEqualTo(12.34);
        assertThat(MarketJson.asDoubleOrNull(e.get("b"))).isNull();
        assertThat(MarketJson.asDoubleOrNull(e.get("e"))).isEqualTo(5.6);
        assertThat(MarketJson.asLongOrNull(e.get("f"))).isEqualTo(7L);

        JsonObject arrData = obj("{\"total\":2,\"diff\":[{\"f12\":\"600519\"},{\"f12\":\"000001\"}]}");
        JsonObject objData = obj("{\"total\":2,\"diff\":{\"0\":{\"f12\":\"600519\"},\"1\":{\"f12\":\"000001\"}}}");
        assertThat(MarketJson.diffList(arrData)).hasSize(2);
        assertThat(MarketJson.diffList(objData)).hasSize(2);
        assertThat(MarketJson.total(objData)).isEqualTo(2);
    }

    @Test public void parseTrendKlineDetailLines() {
        MinutePoint mp = MarketParsers.parseTrendLine("2024-12-05 09:30,10.00,10.05,10.06,9.99,1234,1234000,10.02");
        assertThat(mp).isNotNull();
        assertThat(mp.time).isEqualTo("09:30");
        assertThat(mp.price).isEqualTo(10.05);
        assertThat(mp.avgPrice).isEqualTo(10.02);

        Candle c = MarketParsers.parseKlineLine("2024-12-05,10.00,10.80,11.00,9.90,52000,5500000,10.5,8.0,0.80,1.23");
        assertThat(c).isNotNull();
        assertThat(c.open).isEqualTo(10.00);
        assertThat(c.close).isEqualTo(10.80);
        assertThat(c.volumeHand).isEqualTo(52_000L);

        Tick buy = MarketParsers.parseDetailLine("14:56:59,58.20,324,2,186768");
        assertThat(buy.side).isEqualTo(TickSide.BUY);
        assertThat(buy.amountYuan).isWithin(0.01).of(58.20 * 324 * 100);
    }

    @Test public void parseTencentSnapshotsAndSupport() {
        String[] f = new String[60];
        Arrays.fill(f, "0");
        f[0] = "1"; f[1] = "贵州茅台"; f[2] = "600519"; f[3] = "1682.10"; f[4] = "1670.00";
        f[5] = "1675.00"; f[6] = "28000"; f[31] = "12.10"; f[32] = "0.72"; f[33] = "1688.00";
        f[34] = "1666.00"; f[36] = "28000"; f[37] = "470000"; f[44] = "21020"; f[45] = "21020";
        f[47] = "1837.00"; f[48] = "1503.00";
        List<QuoteSnapshot> list = MarketParsers.parseTencentSnapshots("v_sh600519=\"" + String.join("~", f) + "\";");
        assertThat(list).hasSize(1);
        assertThat(list.get(0).amountYuan).isWithin(1.0).of(470_000.0 * 10_000.0);
        assertThat(list.get(0).totalMarketCapYuan).isWithin(1.0).of(21_020.0 * 1e8);

        assertThat(TencentSource.supports("600519")).isTrue();
        assertThat(TencentSource.supports("920001")).isFalse();
        assertThat(TencentSource.supports("BK1036")).isFalse();
        assertThat(MarketParsers.encodeFs("m:1 t:2,m:1 t:23")).isEqualTo("m%3A1+t%3A2%2Cm%3A1+t%3A23");
    }

    @Test public void parseEmSnapshotScalesPriceNotVolume() {
        JsonObject o = obj("{\"f12\":\"BK1036\",\"f14\":\"半导体\",\"f43\":123456,\"f170\":321,\"f48\":89200000000,\"f47\":5200000}");
        QuoteSnapshot s = MarketParsers.parseEmSnapshot(o, "90.BK1036", "", 0.01);
        assertThat(s.price).isEqualTo(1234.56);
        assertThat(s.changePct).isEqualTo(3.21);
        assertThat(s.amountYuan).isEqualTo(8.92e10);
        assertThat(s.volumeHand).isEqualTo(5_200_000L);
    }

    @Test public void parseEmBreadthBucketsArrayAndObject() throws Exception {
        JsonObject arr = obj("{\"rc\":0,\"data\":{\"fenbu\":[{\"-11\":3},{\"0\":143},{\"11\":2}]}}");
        assertThat(MarketParsers.parseEmBreadthBuckets(arr)).containsExactly(
            new BreadthBucket(-11, 3), new BreadthBucket(0, 143), new BreadthBucket(11, 2)).inOrder();
        JsonObject o = obj("{\"rc\":0,\"data\":{\"fenbu\":{\"-10\":88,\"0\":143,\"10\":5}}}");
        assertThat(MarketParsers.parseEmBreadthBuckets(o)).hasSize(3);
        try {
            MarketParsers.parseEmBreadthBuckets(obj("{\"rc\":0,\"data\":{\"other\":1}}"));
            throw new AssertionError("expected WanError");
        } catch (WanError e) {
            assertThat(e.kind).isEqualTo(WanErrorKind.PARSE);
        }
    }

    @Test public void tradingCalendarChecks() {
        long thu10 = ZonedDateTime.of(2024, 12, 5, 10, 0, 0, 0, TradingCalendar.ZONE).toInstant().toEpochMilli();
        long thu12 = ZonedDateTime.of(2024, 12, 5, 12, 0, 0, 0, TradingCalendar.ZONE).toInstant().toEpochMilli();
        long sat = ZonedDateTime.of(2024, 12, 7, 10, 0, 0, 0, TradingCalendar.ZONE).toInstant().toEpochMilli();
        assertThat(TradingCalendar.isContinuousTrading(thu10)).isTrue();
        assertThat(TradingCalendar.isContinuousTrading(thu12)).isFalse();
        assertThat(TradingCalendar.isAfterClose(sat)).isTrue();
    }
}

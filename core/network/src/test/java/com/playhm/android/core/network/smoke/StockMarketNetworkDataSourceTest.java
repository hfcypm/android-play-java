package com.playhm.android.core.network.smoke;

import static com.google.common.truth.Truth.assertThat;
import com.playhm.android.core.model.*;
import com.playhm.android.core.network.client.StockMarketNetworkDataSource;
import java.nio.charset.Charset;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okio.Buffer;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class StockMarketNetworkDataSourceTest {
    private MockWebServer tencentServer;
    private MockWebServer eastMoneyServer;
    private StockMarketNetworkDataSource dataSource;

    @Before
    public void setUp() throws Exception {
        tencentServer = new MockWebServer();
        eastMoneyServer = new MockWebServer();
        tencentServer.start();
        eastMoneyServer.start();
        String tx = tencentServer.url("/").toString().replaceAll("/$", "");
        String em = eastMoneyServer.url("/").toString().replaceAll("/$", "");
        dataSource = new StockMarketNetworkDataSource(new OkHttpClient.Builder().build(), tx, tx, List.of(tx), em, em, em);
    }

    @After
    public void tearDown() throws Exception {
        tencentServer.shutdown();
        eastMoneyServer.shutdown();
    }

    @Test
    public void searchStocksParsesSmartboxAndEnrichesGb18030Quote() throws Exception {
        tencentServer.enqueue(new MockResponse().setResponseCode(200).setBody(
            "v_hint=\"sh~600519~\\u8d35\\u5dde\\u8305\\u53f0~gzmt~GP-A^hk~00700~\\u817e\\u8baf~tx~GP\";"
        ));
        String line = buildTencentQuoteLine("sh600519", "贵州茅台", "600519", "1528.00", "1495.00", "1500.00", "33.00", "2.21", "1535.00", "1492.00");
        Buffer buf = new Buffer().write(line.getBytes(Charset.forName("GB18030")));
        tencentServer.enqueue(new MockResponse().setResponseCode(200).setBody(buf));

        List<StockSearchCandidate> results = dataSource.searchStocks("茅台");
        assertThat(results).hasSize(1);
        StockSearchCandidate m = results.get(0);
        assertThat(m.symbol).isEqualTo("sh600519");
        assertThat(m.name).isEqualTo("贵州茅台");
        assertThat(m.board).isEqualTo(StockMarketBoard.SH_MAIN);
        assertThat(m.price).isWithin(0.01).of(1528.00);
        assertThat(m.changePercent).isWithin(0.01).of(2.21);
    }

    @Test
    public void fetchStockQuoteFallsBackToEastMoneyWhenTencentFails() throws Exception {
        tencentServer.enqueue(new MockResponse().setResponseCode(502));
        eastMoneyServer.enqueue(new MockResponse().setResponseCode(200).setBody(
            "{\"data\":{\"f57\":\"300750\",\"f58\":\"宁德时代\",\"f43\":248.60,\"f60\":242.00,"
                + "\"f46\":243.50,\"f44\":251.20,\"f45\":241.80,\"f47\":365000,\"f48\":9020000000,"
                + "\"f51\":290.40,\"f52\":193.60,\"f86\":1764918000,\"f116\":1095000000000,"
                + "\"f117\":968000000000,\"f162\":22.45,\"f167\":5.12,\"f168\":1.68,\"f169\":6.60,"
                + "\"f170\":2.73,\"f171\":3.88,\"f19\":248.59,\"f20\":120,\"f17\":248.58,\"f18\":95,"
                + "\"f39\":248.61,\"f40\":88,\"f37\":248.62,\"f38\":140}}"
        ));
        StockQuoteDetail detail = dataSource.fetchStockQuote("sz300750");
        assertThat(detail.name).isEqualTo("宁德时代");
        assertThat(detail.board).isEqualTo(StockMarketBoard.SZ_CHINEXT);
        assertThat(detail.price).isWithin(0.01).of(248.60);
        assertThat(detail.limitUp).isWithin(0.01).of(290.40);
        assertThat(detail.bidLevels.get(0).price).isWithin(0.01).of(248.59);
        assertThat(detail.askLevels.get(0).price).isWithin(0.01).of(248.61);
        assertThat(detail.source).isEqualTo(StockMarketNetworkDataSource.SOURCE_EAST_MONEY);
    }

    @Test
    public void fetchIntradayAndKlineSeriesParseVwapAndMovingAverages() throws Exception {
        tencentServer.enqueue(new MockResponse().setResponseCode(200).setBody(
            "{\"code\":0,\"data\":{\"sh600519\":{\"qt\":{\"sh600519\":[\"1\",\"贵州茅台\",\"600519\",\"1528.00\",\"1500.00\"]},"
                + "\"data\":[{\"date\":\"20261205\",\"prec\":\"1500.00\",\"data\":["
                + "\"0930 1505.00 100 15050000.00\",\"0931 1515.00 260 39290000.00\",\"0932 1528.00 400 60682000.00\"]}]}}}"
        ));
        StockIntradaySeries intraday = dataSource.fetchIntradaySeries("sh600519", 1);
        assertThat(intraday.prevClose).isWithin(0.01).of(1500.00);
        assertThat(intraday.points).hasSize(3);
        assertThat(intraday.points.get(0).time).isEqualTo("09:30");
        assertThat(intraday.points.get(1).volumeHands).isEqualTo(160L);
        assertThat(intraday.points.get(2).avgPrice).isGreaterThan(1500.0);

        StringBuilder rows = new StringBuilder();
        for (int d = 1; d <= 25; d++) {
            if (d > 1) rows.append(',');
            double base = 1480.0 + d;
            rows.append(String.format(Locale.US, "[\"2026-11-%02d\",\"%.1f\",\"%.1f\",\"%.1f\",\"%.1f\",\"32500\"]",
                d, base - 3, base, base + 8, base - 6));
        }
        tencentServer.enqueue(new MockResponse().setResponseCode(200).setBody(
            "{\"code\":0,\"data\":{\"sh600519\":{\"qfqday\":[" + rows + "]}}}"
        ));
        StockKlineSeries kline = dataSource.fetchKlineSeries("sh600519", StockChartPeriod.KLINE_DAY, 60);
        assertThat(kline.bars).hasSize(25);
        StockCandleBar last = kline.bars.get(24);
        assertThat(last.ma5).isNotNull();
        assertThat(last.ma10).isNotNull();
        assertThat(last.ma20).isNotNull();
    }

    private static String buildTencentQuoteLine(String sym, String name, String code, String price, String prev,
                                                String open, String chg, String pct, String high, String low) {
        String[] s = new String[55];
        Arrays.fill(s, "0");
        s[0] = "1"; s[1] = name; s[2] = code; s[3] = price; s[4] = prev; s[5] = open;
        s[6] = "128000"; s[9] = "1527.90"; s[10] = "42"; s[19] = "1528.10"; s[20] = "38";
        s[30] = "20261205150000"; s[31] = chg; s[32] = pct; s[33] = high; s[34] = low;
        s[37] = "195600"; s[38] = "1.02"; s[39] = "25.4"; s[43] = "2.88"; s[44] = "19180";
        s[45] = "19180"; s[46] = "7.65"; s[47] = "1644.50"; s[48] = "1345.50"; s[49] = "1.18";
        return "v_" + sym + "=\"" + String.join("~", s) + "\";";
    }
}

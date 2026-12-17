package com.playhm.android.core.network.smoke;

import static com.google.common.truth.Truth.assertThat;
import com.playhm.android.core.model.StockFlashItem;
import com.playhm.android.core.model.StockFlashPage;
import com.playhm.android.core.network.client.StockFlashNetworkDataSource;
import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class StockFlashNetworkDataSourceTest {
    private MockWebServer sinaServer;
    private MockWebServer eastMoneyServer;
    private StockFlashNetworkDataSource dataSource;

    @Before
    public void setUp() throws Exception {
        sinaServer = new MockWebServer();
        eastMoneyServer = new MockWebServer();
        sinaServer.start();
        eastMoneyServer.start();
        String sinaUrl = sinaServer.url("/").toString();
        String emUrl = eastMoneyServer.url("/").toString();
        dataSource = new StockFlashNetworkDataSource(
            new OkHttpClient.Builder().build(),
            sinaUrl.substring(0, sinaUrl.length() - 1),
            emUrl.substring(0, emUrl.length() - 1)
        );
    }

    @After
    public void tearDown() throws Exception {
        sinaServer.shutdown();
        eastMoneyServer.shutdown();
    }

    @Test
    public void fetchesPageFromSinaPrimaryAndExtractsTitleAndContent() throws Exception {
        sinaServer.enqueue(new MockResponse().setResponseCode(200).setBody(
            "{\"result\":{\"status\":{\"code\":0,\"msg\":\"OK\"},\"data\":{\"feed\":{\"list\":["
                + "{\"id\":389001,\"rich_text\":\"【央行开展1000亿元逆回购操作】人民银行今日以固定利率、数量招标方式开展了1000亿元7天期逆回购操作，操作利率1.50%。\","
                + "\"create_time\":\"2026-12-05 09:25:10\",\"docurl\":\"https://finance.sina.com.cn/7x24/389001.shtml\","
                + "\"is_focus\":1,\"tag\":[{\"id\":\"10\",\"name\":\"A股\"},{\"id\":\"1\",\"name\":\"宏观\"}]}"
                + "],\"page_info\":{\"totalPage\":12}}}}}"
        ));
        StockFlashPage page = dataSource.fetchFlashPage(1, "", StockFlashPage.PAGE_SIZE);
        RecordedRequest req = sinaServer.takeRequest();
        assertThat(req.getRequestUrl().queryParameter("page_size")).isEqualTo("30");
        assertThat(req.getRequestUrl().queryParameter("tag_id")).isEqualTo("10");
        assertThat(page.activeSource).isEqualTo(StockFlashNetworkDataSource.SOURCE_SINA);
        assertThat(page.hasMore).isTrue();
        assertThat(page.nextPage).isEqualTo(2);
        assertThat(page.items).hasSize(1);
        StockFlashItem first = page.items.get(0);
        assertThat(first.title).isEqualTo("央行开展1000亿元逆回购操作");
        assertThat(first.content).contains("人民银行今日以固定利率");
        assertThat(first.important).isTrue();
        assertThat(first.tags).containsExactly("A股", "宏观");
    }

    @Test
    public void automaticallyFailsOverToEastMoneyWhenPrimaryFails() throws Exception {
        sinaServer.enqueue(new MockResponse().setResponseCode(502));
        eastMoneyServer.enqueue(new MockResponse().setResponseCode(200).setBody(
            "jQuery1830_1764900000({\"code\":\"1\",\"data\":{\"fastNewsList\":["
                + "{\"code\":\"20261205998877\",\"title\":\"沪深两市午后放量拉升\","
                + "\"summary\":\"【沪深两市午后放量拉升】创业板指涨超2%，半导体与算力板块掀起涨停潮。\","
                + "\"showTime\":\"2026-12-05 13:45:00\",\"realSort\":\"1764913500001\","
                + "\"titleColor\":1,\"stockList\":[\"1.688981\",\"0.300750\"]}]}})"
        ));
        StockFlashPage page = dataSource.fetchFlashPage(1, "", 1);
        assertThat(eastMoneyServer.takeRequest().getRequestUrl().queryParameter("pageSize")).isEqualTo("1");
        assertThat(page.activeSource).isEqualTo(StockFlashNetworkDataSource.SOURCE_EAST_MONEY);
        assertThat(page.nextCursor).isEqualTo("em:1764913500001");
        assertThat(page.hasMore).isTrue();
        StockFlashItem item = page.items.get(0);
        assertThat(item.title).isEqualTo("沪深两市午后放量拉升");
        assertThat(item.content).isEqualTo("创业板指涨超2%，半导体与算力板块掀起涨停潮。");
        assertThat(item.tags).containsExactly("688981", "300750");
    }
}

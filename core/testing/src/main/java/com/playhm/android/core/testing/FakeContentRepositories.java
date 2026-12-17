package com.playhm.android.core.testing;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.*;
import com.playhm.android.core.model.*;
import java.util.*;

public final class FakeContentRepositories {
    private FakeContentRepositories() { }

    public static final class FakeHomeRepository implements HomeRepository {
        public AppResult<List<Banner>> bannersResult = new AppResult.Success<>(List.of(new Banner(1L, "Banner", "", "https://wanandroid.com")));
        public final Map<Integer, AppResult<PageData<Article>>> pages = new HashMap<>();
        @NonNull @Override public AppResult<List<Banner>> getBanners(boolean f) { return bannersResult; }
        @NonNull @Override public AppResult<PageData<Article>> getHomeArticles(int page, boolean f) {
            return pages.getOrDefault(page, new AppResult.Success<>(new PageData<>(List.of(PlayHmTestFixtures.sampleArticle(page * 10L + 1L)), page >= 1, 2)));
        }
    }

    public static final class FakeProjectRepository implements ProjectRepository {
        public AppResult<List<ProjectTab>> tabsResult = new AppResult.Success<>(List.of(new ProjectTab(294L, "完整项目"), new ProjectTab(402L, "跨平台应用")));
        public final Map<Pair<Long, Integer>, AppResult<PageData<ProjectItem>>> pagesByCid = new HashMap<>();
        @NonNull @Override public AppResult<List<ProjectTab>> getProjectTabs(boolean f) { return tabsResult; }
        @NonNull @Override public AppResult<PageData<ProjectItem>> getProjectArticles(long cid, int page, boolean f) {
            return pagesByCid.getOrDefault(Pair.of(cid, page), new AppResult.Success<>(new PageData<>(List.of(
                new ProjectItem(cid * 100 + page, "Project-" + cid + "-" + page, "Clean Architecture", "", "playhm", "2026-12-05", "https://www.wanandroid.com/p/" + cid + "/" + page)
            ), true, 1)));
        }
    }

    public static final class FakeSystemRepository implements SystemRepository {
        public List<TreeChapter> chapters = List.of(new TreeChapter(150L, "开发环境", List.of(new TreeSection(60L, "Android Studio相关"), new TreeSection(169L, "gradle"))));
        public int fetchCalls = 0;
        public final Map<Pair<Long, Integer>, AppResult<PageData<Article>>> articlesByCidPage = new HashMap<>();
        @NonNull @Override public AppResult<List<TreeChapter>> getTreeChapters(boolean f) { return new AppResult.Success<>(chapters); }
        @NonNull @Override public AppResult<TreeChapter> getChapterById(long id, boolean f) {
            for (TreeChapter c : chapters) if (c.id == id) return new AppResult.Success<>(c);
            return new AppResult.Success<>(null);
        }
        @NonNull @Override public AppResult<PageData<Article>> getTreeArticles(long cid, int page, boolean f) {
            fetchCalls++;
            return articlesByCidPage.getOrDefault(Pair.of(cid, page), new AppResult.Success<>(new PageData<>(List.of(
                PlayHmTestFixtures.sampleArticle(cid * 10 + page, "Sec-" + cid + "-" + page)
            ), true, 1)));
        }
    }

    public static final class FakeSettingsRepository implements SettingsRepository {
        private final MutableStateHolder<UserSettings> state = new MutableStateHolder<>(new UserSettings());
        @NonNull @Override public StateHolder<UserSettings> getUserSettings() { return state; }
        @Override public void setThemeMode(@NonNull ThemeMode m) { state.update(s -> s.withThemeMode(m)); }
        @Override public void setLanguageMode(@NonNull LanguageMode m) { state.update(s -> s.withLanguageMode(m)); }
        @Override public void setSkin(@NonNull AppSkin m) { state.update(s -> s.withSkin(m)); }
        @Override public void setReaderFontRatio(@NonNull ReaderFontRatio m) { state.update(s -> s.withReaderFontRatio(m)); }
        @Override public void setQuoteColorScheme(@NonNull QuoteColorScheme m) { state.update(s -> s.withQuoteColorScheme(m)); }
        @Override public void setLabToolOrder(@NonNull List<String> o) { state.update(s -> s.withLabToolOrder(o)); }
    }

    public static final class FakeOfficialRepository implements OfficialRepository {
        public List<WxChapter> chapters = List.of(new WxChapter(408L, "鸿洋"), new WxChapter(409L, "郭霖"));
        @NonNull @Override public AppResult<List<WxChapter>> getWxChapters(boolean f) { return new AppResult.Success<>(chapters); }
        @NonNull @Override public AppResult<PageData<Article>> getWxArticles(long id, int page, boolean f) {
            return new AppResult.Success<>(new PageData<>(List.of(PlayHmTestFixtures.sampleArticle(id * 10 + page, "Wx-" + id + "-" + page)), true, 1));
        }
    }

    public static final class FakeNetTestRepository implements NetTestRepository {
        @NonNull @Override public AppResult<HttpBinRawEcho> runGetRaw() { return new AppResult.Success<>(new HttpBinRawEcho(200, 24L, "{\"url\":\"https://httpbin.org/get\"}")); }
        @NonNull @Override public AppResult<HttpBinTypedEcho> runGetTyped() { return new AppResult.Success<>(new HttpBinTypedEcho("https://httpbin.org/get", "203.0.113.10")); }
        @NonNull @Override public AppResult<HttpBinRawEcho> runPostJson(@NonNull String n, @NonNull String fw) { return new AppResult.Success<>(new HttpBinRawEcho(200, 31L, "{\"json\":{\"name\":\"" + n + "\"}}")); }
    }

    public static final class FakeStockFlashRepository implements StockFlashRepository {
        public final Map<Integer, AppResult<StockFlashPage>> pages = new HashMap<>();
        @NonNull @Override public AppResult<StockFlashPage> getFlashPage(int page, @NonNull String cursor, int pageSize) {
            if (pages.containsKey(page)) return pages.get(page);
            int start = (page - 1) * pageSize + 1;
            List<StockFlashItem> items = new ArrayList<>();
            for (int idx = start; idx < start + pageSize; idx++) {
                items.add(new StockFlashItem("sina_" + idx, "沪深两市实时快讯 #" + idx,
                    "第 " + idx + " 条 A 股快讯详情。", String.format(Locale.US, "2026-12-05 14:%02d:18", idx % 60),
                    "新浪7×24", List.of("A股", idx % 3 == 0 ? "焦点" : "市场"), "https://finance.sina.com.cn/7x24/?id=" + idx, idx % 4 == 1));
            }
            return new AppResult.Success<>(new StockFlashPage(items, page + 1, "", page < 3, "新浪7×24"));
        }
    }
}

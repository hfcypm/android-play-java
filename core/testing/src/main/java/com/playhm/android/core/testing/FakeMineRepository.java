package com.playhm.android.core.testing;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.async.Pair;
import com.playhm.android.core.common.async.Unit;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.MineRepository;
import com.playhm.android.core.model.*;
import java.util.*;

public final class FakeMineRepository implements MineRepository {
    public final List<Pair<String, String>> addedShares = new ArrayList<>();
    public AppResult<Unit> collectArticleResult = new AppResult.Success<>(Unit.INSTANCE);
    public AppResult<Unit> uncollectFeedResult = new AppResult.Success<>(Unit.INSTANCE);
    public AppResult<PageData<CoinRecord>> coinRecordsResult = new AppResult.Success<>(new PageData<>(Collections.emptyList(), true, 0));
    public AppResult<PageData<CollectArticle>> collectedArticlesResult = new AppResult.Success<>(new PageData<>(Collections.emptyList(), true, 0));

    @NonNull @Override public AppResult<PageData<CoinRecord>> getCoinRecords(int page) { return coinRecordsResult; }
    @NonNull @Override public AppResult<PageData<CoinRankEntry>> getCoinRank(int page, boolean f) { return new AppResult.Success<>(new PageData<>(Collections.emptyList(), true, 0)); }
    public java.util.function.IntFunction<AppResult<PageData<CollectArticle>>> loadCollectedArticles = page -> collectedArticlesResult;
    public java.util.function.LongFunction<AppResult<Unit>> collect = id -> collectArticleResult;

    @NonNull @Override public AppResult<PageData<CollectArticle>> getCollectedArticles(int page) { return loadCollectedArticles.apply(page); }
    @NonNull @Override public AppResult<Unit> collectArticle(long id) { return collect.apply(id); }
    @NonNull @Override public AppResult<Unit> uncollectFromFeed(long id) { return uncollectFeedResult; }
    @NonNull @Override public AppResult<Unit> uncollect(long id, long originId) { return new AppResult.Success<>(Unit.INSTANCE); }
    @NonNull @Override public AppResult<PageData<Article>> getMyShares(int page) { return new AppResult.Success<>(new PageData<>(Collections.emptyList(), true, 0)); }
    @NonNull @Override public AppResult<Unit> addShare(@NonNull String title, @NonNull String link) {
        addedShares.add(Pair.of(title, link)); return new AppResult.Success<>(Unit.INSTANCE);
    }
    @NonNull @Override public AppResult<Unit> deleteShare(long id) { return new AppResult.Success<>(Unit.INSTANCE); }
}

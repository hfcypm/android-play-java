package com.playhm.android.core.domain.repository;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.async.Unit;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.model.Article;
import com.playhm.android.core.model.CoinRankEntry;
import com.playhm.android.core.model.CoinRecord;
import com.playhm.android.core.model.CollectArticle;
import com.playhm.android.core.model.PageData;

public interface MineRepository {
    @NonNull AppResult<PageData<CoinRecord>> getCoinRecords(int page);
    @NonNull AppResult<PageData<CoinRankEntry>> getCoinRank(int page, boolean forceRefresh);
    @NonNull default AppResult<PageData<CoinRankEntry>> getCoinRank(int page) { return getCoinRank(page, false); }
    @NonNull AppResult<PageData<CollectArticle>> getCollectedArticles(int page);
    @NonNull AppResult<Unit> collectArticle(long articleId);
    @NonNull AppResult<Unit> uncollectFromFeed(long articleId);
    @NonNull AppResult<Unit> uncollect(long id, long originId);
    @NonNull AppResult<PageData<Article>> getMyShares(int page);
    @NonNull AppResult<Unit> addShare(@NonNull String title, @NonNull String link);
    @NonNull AppResult<Unit> deleteShare(long id);
}

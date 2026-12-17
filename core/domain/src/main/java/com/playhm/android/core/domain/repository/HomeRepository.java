package com.playhm.android.core.domain.repository;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.model.Article;
import com.playhm.android.core.model.Banner;
import com.playhm.android.core.model.PageData;
import java.util.List;

public interface HomeRepository {
    @NonNull AppResult<List<Banner>> getBanners(boolean forceRefresh);
    @NonNull default AppResult<List<Banner>> getBanners() { return getBanners(false); }
    @NonNull AppResult<PageData<Article>> getHomeArticles(int page, boolean forceRefresh);
    @NonNull default AppResult<PageData<Article>> getHomeArticles(int page) { return getHomeArticles(page, false); }
}

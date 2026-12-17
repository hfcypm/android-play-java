package com.playhm.android.core.domain.repository;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.model.Article;
import com.playhm.android.core.model.PageData;
import com.playhm.android.core.model.WxChapter;
import java.util.List;

public interface OfficialRepository {
    @NonNull AppResult<List<WxChapter>> getWxChapters(boolean forceRefresh);
    @NonNull default AppResult<List<WxChapter>> getWxChapters() { return getWxChapters(false); }
    @NonNull AppResult<PageData<Article>> getWxArticles(long chapterId, int page, boolean forceRefresh);
    @NonNull default AppResult<PageData<Article>> getWxArticles(long chapterId, int page) { return getWxArticles(chapterId, page, false); }
}

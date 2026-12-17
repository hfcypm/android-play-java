package com.playhm.android.core.domain.repository;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.model.Article;
import com.playhm.android.core.model.PageData;
import com.playhm.android.core.model.TreeChapter;
import java.util.List;

public interface SystemRepository {
    @NonNull AppResult<List<TreeChapter>> getTreeChapters(boolean forceRefresh);
    @NonNull default AppResult<List<TreeChapter>> getTreeChapters() { return getTreeChapters(false); }
    @NonNull AppResult<TreeChapter> getChapterById(long chapterId, boolean forceRefresh);
    @NonNull default AppResult<TreeChapter> getChapterById(long chapterId) { return getChapterById(chapterId, false); }
    @NonNull AppResult<PageData<Article>> getTreeArticles(long cid, int page, boolean forceRefresh);
    @NonNull default AppResult<PageData<Article>> getTreeArticles(long cid, int page) { return getTreeArticles(cid, page, false); }
}

package com.playhm.android.core.data.repository;

import androidx.annotation.NonNull;
import com.google.gson.reflect.TypeToken;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.data.cache.PublicCacheCoordinator;
import com.playhm.android.core.domain.repository.SystemRepository;
import com.playhm.android.core.model.*;
import com.playhm.android.core.network.client.WanHttpClient;
import com.playhm.android.core.network.dto.WanDtos;
import com.playhm.android.core.network.mapper.WanMappers;
import com.playhm.android.core.network.policy.WanEndpoints;
import java.lang.reflect.Type;
import java.util.*;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public final class DefaultSystemRepository implements SystemRepository {
    private static final Type TREE_LIST_TYPE = new TypeToken<List<WanDtos.TreeDto>>() { }.getType();
    private final WanHttpClient wanHttpClient;
    private final PublicCacheCoordinator cache;

    @Inject public DefaultSystemRepository(@NonNull WanHttpClient wanHttpClient, @NonNull PublicCacheCoordinator cache) {
        this.wanHttpClient = wanHttpClient; this.cache = cache;
    }

    @NonNull @Override
    public AppResult<List<TreeChapter>> getTreeChapters(boolean forceRefresh) {
        String path = WanEndpoints.tree();
        return cache.fetchCached("wan:" + path, "wan:tree", PublicCacheCoordinator.TREE_TTL_MS,
            forceRefresh, TREE_LIST_TYPE, () -> wanHttpClient.requestData(TREE_LIST_TYPE, path),
            (List<WanDtos.TreeDto> list) -> {
                List<TreeChapter> out = new ArrayList<>();
                for (WanDtos.TreeDto d : list) out.add(WanMappers.toDomain(d));
                return out;
            });
    }

    @NonNull @Override
    public AppResult<TreeChapter> getChapterById(long chapterId, boolean forceRefresh) {
        AppResult<List<TreeChapter>> r = getTreeChapters(forceRefresh);
        if (r instanceof AppResult.Success<List<TreeChapter>> s) {
            for (TreeChapter c : s.data) if (c.id == chapterId) return new AppResult.Success<>(c);
            return new AppResult.Success<>(null);
        }
        return new AppResult.Error<>(((AppResult.Error<?>) r).error);
    }

    @NonNull @Override
    public AppResult<PageData<Article>> getTreeArticles(long cid, int page, boolean forceRefresh) {
        String path = WanEndpoints.treeArticles(cid, page);
        long ttl = page == 0 ? PublicCacheCoordinator.TREE_ARTICLES_TTL_MS : PublicCacheCoordinator.PUBLIC_TTL_MS;
        return cache.fetchCached("wan:" + path, "wan:tree-articles:" + cid, ttl,
            forceRefresh, WanDtos.ArticlePageDto.class, () -> wanHttpClient.requestData(WanDtos.ArticlePageDto.class, path),
            (WanDtos.ArticlePageDto dto) -> {
                List<Article> out = new ArrayList<>();
                if (dto.datas != null) for (WanDtos.ArticleDto d : dto.datas) out.add(WanMappers.toDomain(d));
                return new PageData<>(out, dto.over, dto.total);
            });
    }
}

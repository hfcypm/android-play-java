package com.playhm.android.core.data.repository;

import androidx.annotation.NonNull;
import com.google.gson.reflect.TypeToken;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.data.cache.PublicCacheCoordinator;
import com.playhm.android.core.domain.repository.OfficialRepository;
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
public final class DefaultOfficialRepository implements OfficialRepository {
    private static final Type CH_LIST_TYPE = new TypeToken<List<WanDtos.WxChapterDto>>() { }.getType();
    private final WanHttpClient wanHttpClient;
    private final PublicCacheCoordinator cache;

    @Inject public DefaultOfficialRepository(@NonNull WanHttpClient wanHttpClient, @NonNull PublicCacheCoordinator cache) {
        this.wanHttpClient = wanHttpClient; this.cache = cache;
    }

    @NonNull @Override
    public AppResult<List<WxChapter>> getWxChapters(boolean forceRefresh) {
        String path = WanEndpoints.wxChapters();
        return cache.fetchCached("wan:" + path, "wan:wx-chapters", PublicCacheCoordinator.PUBLIC_TTL_MS,
            forceRefresh, CH_LIST_TYPE, () -> wanHttpClient.requestData(CH_LIST_TYPE, path),
            (List<WanDtos.WxChapterDto> list) -> {
                List<WxChapter> out = new ArrayList<>();
                for (WanDtos.WxChapterDto d : list) out.add(WanMappers.toDomain(d));
                return out;
            });
    }

    @NonNull @Override
    public AppResult<PageData<Article>> getWxArticles(long chapterId, int page, boolean forceRefresh) {
        String path = WanEndpoints.wxArticleList(chapterId, page);
        return cache.fetchCached("wan:" + path, "wan:wx:" + chapterId, PublicCacheCoordinator.PUBLIC_TTL_MS,
            forceRefresh, WanDtos.ArticlePageDto.class, () -> wanHttpClient.requestData(WanDtos.ArticlePageDto.class, path),
            (WanDtos.ArticlePageDto dto) -> {
                List<Article> out = new ArrayList<>();
                if (dto.datas != null) for (WanDtos.ArticleDto d : dto.datas) out.add(WanMappers.toDomain(d));
                return new PageData<>(out, dto.over, dto.total);
            });
    }
}

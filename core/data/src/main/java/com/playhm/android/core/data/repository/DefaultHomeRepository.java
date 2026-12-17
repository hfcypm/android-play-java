package com.playhm.android.core.data.repository;

import androidx.annotation.NonNull;
import com.google.gson.reflect.TypeToken;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.data.cache.PublicCacheCoordinator;
import com.playhm.android.core.domain.repository.HomeRepository;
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
public final class DefaultHomeRepository implements HomeRepository {
    private static final Type BANNER_LIST_TYPE = new TypeToken<List<WanDtos.BannerDto>>() { }.getType();
    private final WanHttpClient wanHttpClient;
    private final PublicCacheCoordinator cache;

    @Inject public DefaultHomeRepository(@NonNull WanHttpClient wanHttpClient, @NonNull PublicCacheCoordinator cache) {
        this.wanHttpClient = wanHttpClient; this.cache = cache;
    }

    @NonNull @Override
    public AppResult<List<Banner>> getBanners(boolean forceRefresh) {
        String path = WanEndpoints.banners();
        AppResult<List<Banner>> r = cache.fetchCached("wan:" + path, "wan:banner", PublicCacheCoordinator.PUBLIC_TTL_MS,
            forceRefresh, BANNER_LIST_TYPE, () -> wanHttpClient.requestData(BANNER_LIST_TYPE, path),
            (List<WanDtos.BannerDto> list) -> {
                List<Banner> out = new ArrayList<>();
                for (WanDtos.BannerDto d : list) out.add(WanMappers.toDomain(d));
                return out;
            });
        return r instanceof AppResult.Success ? r : new AppResult.Success<>(Collections.emptyList());
    }

    @NonNull @Override
    public AppResult<PageData<Article>> getHomeArticles(int page, boolean forceRefresh) {
        String path = WanEndpoints.articleList(page);
        return cache.fetchCached("wan:" + path, "wan:article", PublicCacheCoordinator.PUBLIC_TTL_MS,
            forceRefresh, WanDtos.ArticlePageDto.class, () -> wanHttpClient.requestData(WanDtos.ArticlePageDto.class, path),
            (WanDtos.ArticlePageDto dto) -> {
                List<Article> out = new ArrayList<>();
                if (dto.datas != null) for (WanDtos.ArticleDto d : dto.datas) out.add(WanMappers.toDomain(d));
                return new PageData<>(out, dto.over, dto.total);
            });
    }
}

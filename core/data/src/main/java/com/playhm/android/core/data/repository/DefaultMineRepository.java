package com.playhm.android.core.data.repository;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.async.Unit;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.data.cache.PublicCacheCoordinator;
import com.playhm.android.core.domain.repository.MineRepository;
import com.playhm.android.core.model.*;
import com.playhm.android.core.network.client.WanHttpClient;
import com.playhm.android.core.network.dto.WanDtos;
import com.playhm.android.core.network.mapper.WanMappers;
import com.playhm.android.core.network.policy.WanEndpoints;
import java.util.*;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public final class DefaultMineRepository implements MineRepository {
    private final WanHttpClient http;
    private final PublicCacheCoordinator cache;

    @Inject public DefaultMineRepository(@NonNull WanHttpClient http, @NonNull PublicCacheCoordinator cache) {
        this.http = http; this.cache = cache;
    }

    @NonNull @Override
    public AppResult<PageData<CoinRecord>> getCoinRecords(int page) {
        return AppResult.runWanCatching(() -> {
            WanDtos.CoinPageDto dto = http.requestData(WanDtos.CoinPageDto.class, WanEndpoints.coinList(page));
            List<CoinRecord> out = new ArrayList<>();
            if (dto.datas != null) for (WanDtos.CoinRecordDto d : dto.datas) out.add(WanMappers.toDomain(d));
            return new PageData<>(out, dto.over, dto.total);
        });
    }

    @NonNull @Override
    public AppResult<PageData<CoinRankEntry>> getCoinRank(int page, boolean forceRefresh) {
        String path = WanEndpoints.coinRank(page);
        return cache.fetchCached("wan:" + path, "wan:coin-rank", PublicCacheCoordinator.PUBLIC_TTL_MS,
            forceRefresh, WanDtos.CoinRankPageDto.class, () -> http.requestData(WanDtos.CoinRankPageDto.class, path),
            (WanDtos.CoinRankPageDto dto) -> {
                List<CoinRankEntry> out = new ArrayList<>();
                if (dto.datas != null) for (WanDtos.CoinRankEntryDto d : dto.datas) out.add(WanMappers.toDomain(d));
                return new PageData<>(out, dto.over, dto.total);
            });
    }

    @NonNull @Override
    public AppResult<PageData<CollectArticle>> getCollectedArticles(int page) {
        return AppResult.runWanCatching(() -> {
            WanDtos.CollectPageDto dto = http.requestData(WanDtos.CollectPageDto.class, WanEndpoints.collectList(page));
            List<CollectArticle> out = new ArrayList<>();
            if (dto.datas != null) for (WanDtos.CollectArticleDto d : dto.datas) out.add(WanMappers.toDomain(d));
            return new PageData<>(out, dto.over, dto.total);
        });
    }

    @NonNull @Override
    public AppResult<Unit> collectArticle(long articleId) {
        return AppResult.runWanCatching(() -> {
            http.requestEnvelope(WanEndpoints.collectInsideArticle(articleId), "POST", Collections.emptyMap(), Collections.emptySet());
            return Unit.INSTANCE;
        });
    }

    @NonNull @Override
    public AppResult<Unit> uncollectFromFeed(long articleId) {
        return AppResult.runWanCatching(() -> {
            http.requestEnvelope(WanEndpoints.uncollectOriginId(articleId), "POST", Collections.emptyMap(), Collections.emptySet());
            return Unit.INSTANCE;
        });
    }

    @NonNull @Override
    public AppResult<Unit> uncollect(long id, long originId) {
        return AppResult.runWanCatching(() -> {
            long norm = originId > 0L ? originId : -1L;
            http.requestEnvelope(WanEndpoints.uncollect(id), "POST", Map.of("originId", Long.toString(norm)), Collections.emptySet());
            return Unit.INSTANCE;
        });
    }

    @NonNull @Override
    public AppResult<PageData<Article>> getMyShares(int page) {
        return AppResult.runWanCatching(() -> {
            WanDtos.MySharePageDto dto = http.requestData(WanDtos.MySharePageDto.class, WanEndpoints.myShares(page));
            List<Article> out = new ArrayList<>();
            if (dto.shareArticles != null && dto.shareArticles.datas != null) {
                for (WanDtos.ArticleDto d : dto.shareArticles.datas) out.add(WanMappers.toDomain(d));
            }
            return new PageData<>(out, dto.shareArticles != null && dto.shareArticles.over,
                dto.shareArticles != null ? dto.shareArticles.total : 0);
        });
    }

    @NonNull @Override
    public AppResult<Unit> addShare(@NonNull String title, @NonNull String link) {
        return AppResult.runWanCatching(() -> {
            http.requestEnvelope(WanEndpoints.addShare(), "POST", Map.of("title", title, "link", link), Collections.emptySet());
            return Unit.INSTANCE;
        });
    }

    @NonNull @Override
    public AppResult<Unit> deleteShare(long id) {
        return AppResult.runWanCatching(() -> {
            http.requestEnvelope(WanEndpoints.deleteShare(id), "POST", Collections.emptyMap(), Collections.emptySet());
            return Unit.INSTANCE;
        });
    }
}

package com.playhm.android.core.data.repository;

import androidx.annotation.NonNull;
import com.google.gson.reflect.TypeToken;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.data.cache.PublicCacheCoordinator;
import com.playhm.android.core.domain.repository.ProjectRepository;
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
public final class DefaultProjectRepository implements ProjectRepository {
    private static final Type TAB_LIST_TYPE = new TypeToken<List<WanDtos.ProjectTabDto>>() { }.getType();
    private final WanHttpClient wanHttpClient;
    private final PublicCacheCoordinator cache;

    @Inject public DefaultProjectRepository(@NonNull WanHttpClient wanHttpClient, @NonNull PublicCacheCoordinator cache) {
        this.wanHttpClient = wanHttpClient; this.cache = cache;
    }

    @NonNull @Override
    public AppResult<List<ProjectTab>> getProjectTabs(boolean forceRefresh) {
        String path = WanEndpoints.projectTabs();
        return cache.fetchCached("wan:" + path, "wan:project-tabs", PublicCacheCoordinator.PUBLIC_TTL_MS,
            forceRefresh, TAB_LIST_TYPE, () -> wanHttpClient.requestData(TAB_LIST_TYPE, path),
            (List<WanDtos.ProjectTabDto> list) -> {
                List<ProjectTab> out = new ArrayList<>();
                for (WanDtos.ProjectTabDto d : list) out.add(WanMappers.toDomain(d));
                return out;
            });
    }

    @NonNull @Override
    public AppResult<PageData<ProjectItem>> getProjectArticles(long cid, int page, boolean forceRefresh) {
        String path = WanEndpoints.projectList(cid, page);
        return cache.fetchCached("wan:" + path, "wan:project:" + cid, PublicCacheCoordinator.PUBLIC_TTL_MS,
            forceRefresh, WanDtos.ProjectPageDto.class, () -> wanHttpClient.requestData(WanDtos.ProjectPageDto.class, path),
            (WanDtos.ProjectPageDto dto) -> {
                List<ProjectItem> out = new ArrayList<>();
                if (dto.datas != null) for (WanDtos.ProjectDto d : dto.datas) out.add(WanMappers.toDomain(d));
                return new PageData<>(out, dto.over, dto.total);
            });
    }
}

package com.playhm.android.core.data.cache;

import androidx.annotation.NonNull;
import com.google.gson.Gson;
import com.playhm.android.core.common.clock.Clock;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.database.dao.ApiCacheDao;
import com.playhm.android.core.database.entity.ApiCacheEntity;
import java.lang.reflect.Type;
import java.util.function.Function;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public final class PublicCacheCoordinator {
    public static final long PUBLIC_TTL_MS = 120_000L;
    public static final long TREE_TTL_MS = 5L * 60_000L;
    public static final long TREE_ARTICLES_TTL_MS = 2L * 60_000L;

    @FunctionalInterface
    public interface ThrowingSupplier<T> {
        T get() throws Throwable;
    }

    private final ApiCacheDao apiCacheDao;
    private final Gson gson;
    private final Clock clock;

    @Inject
    public PublicCacheCoordinator(@NonNull ApiCacheDao apiCacheDao, @NonNull Gson gson, @NonNull Clock clock) {
        this.apiCacheDao = apiCacheDao;
        this.gson = gson;
        this.clock = clock;
    }

    @NonNull
    public <Dto, Domain> AppResult<Domain> fetchCached(
        @NonNull String cacheKey,
        @NonNull String tag,
        long ttlMillis,
        boolean forceRefresh,
        @NonNull Type dtoType,
        @NonNull ThrowingSupplier<Dto> networkFetch,
        @NonNull Function<Dto, Domain> mapper
    ) {
        long now = clock.nowMillis();
        ApiCacheEntity existing = null;
        try { existing = apiCacheDao.getByKey(cacheKey); } catch (Exception ignored) { }

        if (!forceRefresh && existing != null && existing.isFresh(now)) {
            Dto cachedDto = decodeSafe(dtoType, existing.payloadJson);
            if (cachedDto != null) return new AppResult.Success<>(mapper.apply(cachedDto));
            try { apiCacheDao.evictByKey(cacheKey); } catch (Exception ignored) { }
        }

        AppResult<Dto> net = AppResult.runWanCatching(networkFetch::get);
        if (net instanceof AppResult.Success<Dto> s) {
            try {
                apiCacheDao.upsert(new ApiCacheEntity(
                    cacheKey, tag, gson.toJson(s.data, dtoType), clock.nowMillis(), ttlMillis
                ));
            } catch (Exception ignored) { }
            return new AppResult.Success<>(mapper.apply(s.data));
        }
        AppResult.Error<Dto> err = (AppResult.Error<Dto>) net;
        if (!forceRefresh && existing != null && err.error.isRetryable()) {
            Dto stale = decodeSafe(dtoType, existing.payloadJson);
            if (stale != null) return new AppResult.Success<>(mapper.apply(stale));
        }
        return new AppResult.Error<>(err.error);
    }

    private <Dto> Dto decodeSafe(Type type, String json) {
        try { return gson.fromJson(json, type); } catch (Exception e) { return null; }
    }
}

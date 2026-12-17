package com.playhm.android.core.data.cache;

import static org.junit.Assert.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.gson.Gson;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.database.dao.ApiCacheDao;
import com.playhm.android.core.database.entity.ApiCacheEntity;
import java.util.*;
import org.junit.Test;

public class PublicCacheCoordinatorTest {
    private static final class MemDao implements ApiCacheDao {
        final Map<String, ApiCacheEntity> map = new HashMap<>();
        @Nullable @Override public ApiCacheEntity getByKey(@NonNull String k) { return map.get(k); }
        @Override public void upsert(@NonNull ApiCacheEntity e) { map.put(e.cacheKey, e); }
        @Override public void evictByKey(@NonNull String k) { map.remove(k); }
        @Override public void evictByTag(@NonNull String t) { map.values().removeIf(v -> t.equals(v.tag)); }
        @Override public void pruneExpired(long n, long m) { map.values().removeIf(v -> (n - v.updatedAt) > m); }
    }

    @Test
    public void fetchCachedFreshStaleFallbackAndCorruptEviction() {
        MemDao dao = new MemDao();
        long[] now = { 1_000_000L };
        PublicCacheCoordinator c = new PublicCacheCoordinator(dao, new Gson(), () -> now[0]);
        int[] hits = { 0 };

        AppResult<String> r1 = c.fetchCached("wan:/banner/json", "wan:banner", 120_000L, false,
            String.class, () -> { hits[0]++; return "payload-v1"; }, String::toUpperCase);
        assertEquals(new AppResult.Success<>("PAYLOAD-V1"), r1);
        assertEquals(1, hits[0]);

        now[0] += 60_000L;
        AppResult<String> r2 = c.fetchCached("wan:/banner/json", "wan:banner", 120_000L, false,
            String.class, () -> { hits[0]++; return "payload-v2"; }, String::toUpperCase);
        assertEquals(new AppResult.Success<>("PAYLOAD-V1"), r2);
        assertEquals(1, hits[0]);

        now[0] += 120_000L;
        AppResult<String> r3 = c.fetchCached("wan:/banner/json", "wan:banner", 120_000L, false,
            String.class, () -> { throw WanError.network("offline"); }, (String s) -> s.toUpperCase());
        assertEquals(new AppResult.Success<>("PAYLOAD-V1"), r3);

        dao.upsert(new ApiCacheEntity("wan:/corrupt", "wan:test", "{not-a-json-string", now[0], 120_000L));
        AppResult<Integer> r4 = c.fetchCached("wan:/corrupt", "wan:test", 120_000L, false,
            Integer.class, () -> 42, x -> x * 2);
        assertEquals(new AppResult.Success<>(84), r4);

        dao.evictByKey("wan:/corrupt");
        AppResult<Integer> r5 = c.fetchCached("wan:/corrupt", "wan:test", 120_000L, false,
            Integer.class, () -> { throw WanError.fromStatus(404); }, (Integer x) -> x);
        assertTrue(r5 instanceof AppResult.Error);
        assertNull(dao.getByKey("wan:/corrupt"));
    }
}
